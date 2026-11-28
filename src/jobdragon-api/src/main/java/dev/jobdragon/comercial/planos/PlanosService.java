package dev.jobdragon.comercial.planos;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.common.error.DomainException;

/** Plano das contas. Quem pode dar ou tirar a Cortesia é conferido por quem chama (painel de ADM). */
@Service
public class PlanosService {

    private final AssinaturaRepository assinaturas;
    private final Clock clock;

    public PlanosService(AssinaturaRepository assinaturas, Clock clock) {
        this.assinaturas = assinaturas;
        this.clock = clock;
    }

    public record PlanoAtual(Plano plano, Origem origem, Instant fim) {
    }

    @Transactional(readOnly = true)
    public Optional<PlanoAtual> atual(UUID userId) {
        Instant agora = clock.instant();
        return assinaturas.findByUserId(userId).filter(a -> a.ativa(agora))
                .map(a -> new PlanoAtual(a.getPlano(), a.getOrigem(), a.getFim()));
    }

    @Transactional(readOnly = true)
    public Map<UUID, PlanoAtual> atuais(Collection<UUID> userIds) {
        Instant agora = clock.instant();
        return assinaturas.findByUserIdIn(userIds).stream().filter(a -> a.ativa(agora))
                .collect(Collectors.toMap(Assinatura::getUserId, a -> new PlanoAtual(a.getPlano(), a.getOrigem(), a.getFim()),
                        (a, b) -> a));
    }

    @Transactional
    public PlanoAtual darCortesia(UUID userId, Plano plano, String motivo, Instant fim, UUID concedidaPor) {
        Instant agora = clock.instant();
        if (fim != null && !fim.isAfter(agora)) {
            throw DomainException.badRequest("invalid_until", "O fim da Cortesia precisa estar no futuro");
        }
        Assinatura assinatura = assinaturas.findByUserId(userId).orElseGet(() -> new Assinatura(userId, agora));
        assinatura.cortesia(plano, motivo, fim, concedidaPor, agora);
        assinaturas.save(assinatura);
        return new PlanoAtual(plano, Origem.CORTESIA, fim);
    }

    /**
     * Pagamento confirmado pela provedora. {@code meses} > 0: pagamento avulso que soma meses ao fim atual (se o plano
     * pago já vale). {@code fim} informado: assinatura recorrente, que vale até a data que a provedora mandar.
     */
    @Transactional
    public PlanoAtual registrarPagamento(UUID userId, Plano plano, Provedor provedor, String assinaturaExterna, int meses, Instant fim) {
        Instant agora = clock.instant();
        Assinatura assinatura = assinaturas.findByUserId(userId).orElseGet(() -> new Assinatura(userId, agora));
        Instant novoFim = fim;
        if (meses > 0) {
            Instant base = assinatura.getOrigem() == Origem.PAGA && assinatura.getPlano() == plano && assinatura.getFim() != null
                    && assinatura.getFim().isAfter(agora) ? assinatura.getFim() : agora;
            novoFim = base.atZone(java.time.ZoneOffset.UTC).plusMonths(meses).toInstant();
        }
        assinatura.paga(plano, provedor, assinaturaExterna, novoFim, agora);
        assinaturas.save(assinatura);
        return new PlanoAtual(plano, Origem.PAGA, novoFim);
    }

    /** Plano do teste grátis: tudo liberado, para a pessoa conhecer o produto inteiro antes de escolher. */
    public static final Plano PLANO_DO_TESTE = Plano.ELITE;
    public static final java.time.Duration DURACAO_DO_TESTE = java.time.Duration.ofDays(5);

    /** Começa o teste grátis de uma conta nova. Conta que já teve qualquer plano não ganha outro teste. */
    @Transactional
    public void iniciarTeste(UUID userId) {
        if (assinaturas.findByUserId(userId).isPresent()) {
            return;
        }
        Instant agora = clock.instant();
        Assinatura assinatura = new Assinatura(userId, agora);
        assinatura.teste(PLANO_DO_TESTE, agora.plus(DURACAO_DO_TESTE), agora);
        assinaturas.save(assinatura);
    }

    /** Assinatura recorrente da pessoa na provedora, se houver (para cancelar). */
    @Transactional(readOnly = true)
    public Optional<Assinatura> recorrente(UUID userId) {
        return assinaturas.findByUserId(userId).filter(Assinatura::renovaSozinha);
    }

    /** Registra que a renovação foi cancelada e devolve até quando o plano continua valendo. */
    @Transactional
    public Instant cancelarRenovacao(UUID userId) {
        Assinatura assinatura = assinaturas.findByUserId(userId)
                .orElseThrow(() -> DomainException.conflict("no_subscription", "Você não tem assinatura com renovação automática."));
        assinatura.cancelarRenovacao(clock.instant());
        return assinatura.getFim();
    }

    @Transactional(readOnly = true)
    public Optional<UUID> donaDaAssinaturaExterna(Provedor provedor, String assinaturaExterna) {
        return assinaturas.findByProvedorAndAssinaturaExterna(provedor, assinaturaExterna).map(Assinatura::getUserId);
    }

    @Transactional
    public void tirarCortesia(UUID userId) {
        Assinatura assinatura = assinaturas.findByUserId(userId)
                .filter(a -> a.getOrigem() == Origem.CORTESIA)
                .orElseThrow(() -> DomainException.conflict("no_courtesy", "Esta conta não tem Cortesia"));
        assinaturas.delete(assinatura);
    }
}
