package dev.jobdragon.comercial.pagamentos;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import dev.jobdragon.comercial.planos.Provedor;

/**
 * Registro dos avisos já processados. As provedoras reenviam o mesmo aviso até receber 200; sem isto, um pagamento de
 * 1 mês poderia virar vários. Roda na transação de quem processa: se o processamento falhar, o registro também volta.
 */
@Component
class PagamentoEventos {

    private final JdbcTemplate jdbc;
    private final Clock clock;

    PagamentoEventos(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** true na primeira vez que o aviso chega; false se já foi processado. */
    boolean primeiraVez(Provedor provedor, String eventoId, String tipo, UUID userId) {
        try {
            jdbc.update("insert into pagamento_evento (id, provedor, evento_id, tipo, user_id, recebido_em) values (?, ?, ?, ?, ?, ?)",
                    UUID.randomUUID(), provedor.name(), cortar(eventoId, 150), cortar(tipo, 80), userId, Timestamp.from(clock.instant()));
            return true;
        } catch (DuplicateKeyException ex) {
            return false;
        }
    }

    private static String cortar(String valor, int max) {
        return valor.length() <= max ? valor : valor.substring(0, max);
    }
}
