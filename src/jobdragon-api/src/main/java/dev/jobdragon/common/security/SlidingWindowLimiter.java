package dev.jobdragon.common.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Janela deslizante em memória: no máximo {@code max} eventos por chave a cada {@code janela}. Com chaves demais
 * (ataque com chaves sempre novas), limpa as vencidas e, se ainda estiver cheio, recusa chaves novas em vez de crescer
 * sem limite. Basta para uma instância; com várias, a troca prevista é por Redis.
 */
public final class SlidingWindowLimiter {

    static final int MAX_CHAVES = 50_000;

    private final int max;
    private final Duration janela;
    private final Clock clock;
    private final Map<String, Deque<Instant>> eventos = new ConcurrentHashMap<>();

    public SlidingWindowLimiter(int max, Duration janela, Clock clock) {
        if (max < 1 || janela.isNegative() || janela.isZero()) {
            throw new IllegalArgumentException("limite inválido");
        }
        this.max = max;
        this.janela = janela;
        this.clock = clock;
    }

    /** Registra o evento e diz se ele está dentro do limite. */
    public boolean permitir(String chave) {
        Instant agora = clock.instant();
        Instant inicio = agora.minus(janela);
        if (eventos.size() > MAX_CHAVES) {
            eventos.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || e.getValue().peekLast().isBefore(inicio);
                }
            });
            if (eventos.size() > MAX_CHAVES && !eventos.containsKey(chave)) {
                return false;
            }
        }
        Deque<Instant> fila = eventos.computeIfAbsent(chave, k -> new ArrayDeque<>());
        synchronized (fila) {
            while (!fila.isEmpty() && fila.peekFirst().isBefore(inicio)) {
                fila.pollFirst();
            }
            if (fila.size() >= max) {
                return false;
            }
            fila.addLast(agora);
            return true;
        }
    }

    public Duration janela() {
        return janela;
    }
}
