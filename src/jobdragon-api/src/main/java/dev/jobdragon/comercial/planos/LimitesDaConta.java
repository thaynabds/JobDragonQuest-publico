package dev.jobdragon.comercial.planos;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.limits.UsageLimits;
import dev.jobdragon.identity.Role;
import dev.jobdragon.identity.UserAccountRepository;

/**
 * Limites da versão hospedada (#275), conferidos no servidor em cada chamada do núcleo. A equipe não tem limite. Sem
 * plano ativo (teste vencido, assinatura encerrada), o que depende de plano responde 402.
 */
@Component
class LimitesDaConta implements UsageLimits {

    private final PlanosService planos;
    private final UserAccountRepository users;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    LimitesDaConta(PlanosService planos, UserAccountRepository users, JdbcTemplate jdbc, Clock clock) {
        this.planos = planos;
        this.users = users;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    public void perfilNovo(UUID userId, long atuais) {
        Optional<Plano> plano = plano(userId);
        if (plano.isEmpty()) {
            return;
        }
        int max = LimitesPlano.de(plano.get()).perfis();
        if (atuais >= max) {
            throw limite("O plano " + nome(plano.get()) + " permite " + max + (max == 1 ? " perfil" : " perfis")
                    + ". Passe para um plano maior para ter mais.");
        }
    }

    @Override
    @Transactional
    public void curriculoParaVaga(UUID userId, UUID jobId) {
        Optional<Plano> plano = plano(userId);
        if (plano.isEmpty()) {
            return;
        }
        int max = LimitesPlano.de(plano.get()).vagasComCurriculoPorMes();
        if (max == LimitesPlano.SEM_LIMITE) {
            return;
        }
        String mes = YearMonth.now(clock.withZone(ZoneOffset.UTC)).toString();
        Integer jaConta = jdbc.queryForObject("select count(*) from uso_curriculo_vaga where user_id = ? and mes = ? and job_id = ?", Integer.class,
                userId, mes, jobId);
        if (jaConta != null && jaConta > 0) {
            return;
        }
        Integer usadas = jdbc.queryForObject("select count(*) from uso_curriculo_vaga where user_id = ? and mes = ?", Integer.class, userId, mes);
        if (usadas != null && usadas >= max) {
            throw limite("O plano " + nome(plano.get()) + " monta currículo e carta para " + max
                    + " vagas por mês. No mês que vem o contador volta a zero, ou passe para o Pro para não ter limite.");
        }
        try {
            jdbc.update("insert into uso_curriculo_vaga (id, user_id, mes, job_id, criado_em) values (?, ?, ?, ?, ?)", UUID.randomUUID(), userId, mes, jobId,
                    Timestamp.from(clock.instant()));
        } catch (DuplicateKeyException ex) {
            // duas abas ao mesmo tempo para a mesma vaga: já contou
        }
    }

    @Override
    public void recurso(UUID userId, Recurso recurso) {
        Optional<Plano> plano = plano(userId);
        if (plano.isEmpty()) {
            return;
        }
        Plano minimo = LimitesPlano.minimo(recurso);
        if (plano.get().ordinal() < minimo.ordinal()) {
            throw limite("Este recurso faz parte do plano " + nome(minimo) + ". Você está no " + nome(plano.get()) + ".");
        }
    }

    @Override
    public int frequenciaMinima(UUID userId) {
        if (equipe(userId)) {
            return 15;
        }
        return planos.atual(userId).map(p -> LimitesPlano.de(p.plano()).frequenciaMinimaMinutos()).orElse(24 * 60);
    }

    @Override
    public boolean coletaAutomatica(UUID userId) {
        return equipe(userId) || planos.atual(userId).isPresent();
    }

    /** Plano que limita a conta; vazio para a equipe (sem limite). Sem plano ativo: 402. */
    private Optional<Plano> plano(UUID userId) {
        if (equipe(userId)) {
            return Optional.empty();
        }
        return Optional.of(planos.atual(userId).orElseThrow(LimitesDaConta::semPlano).plano());
    }

    private boolean equipe(UUID userId) {
        return users.findById(userId).map(u -> u.getRole().atLeast(Role.SUPPORT)).orElse(false);
    }

    static DomainException semPlano() {
        return new DomainException(HttpStatus.PAYMENT_REQUIRED, "plan_required",
                "Seu teste grátis ou plano terminou. Escolha um plano para continuar; seus dados continuam aqui.");
    }

    private static DomainException limite(String mensagem) {
        return new DomainException(HttpStatus.PAYMENT_REQUIRED, "plan_limit", mensagem);
    }

    static String nome(Plano plano) {
        return switch (plano) {
            case ESSENCIAL -> "Essencial";
            case PRO -> "Pro";
            case ELITE -> "Elite";
        };
    }
}
