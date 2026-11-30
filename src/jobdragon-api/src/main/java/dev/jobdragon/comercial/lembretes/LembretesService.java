package dev.jobdragon.comercial.lembretes;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import dev.jobdragon.comercial.lembretes.TextosLembrete.Caso;
import dev.jobdragon.comercial.lembretes.TextosLembrete.Texto;
import dev.jobdragon.email.EmailService;
import dev.jobdragon.notifications.NotificationDraft;
import dev.jobdragon.notifications.NotificationPriority;
import dev.jobdragon.notifications.NotificationService;
import dev.jobdragon.notifications.NotificationType;

/** Avisos antes do dia de pagar (ou do fim do plano) e o aviso de "até quando dá para usar" depois de cancelar. */
@Service
public class LembretesService {

    private static final Logger LOG = LoggerFactory.getLogger(LembretesService.class);
    static final String TOPICO = NotificationType.PLAN_REMINDER.name();
    /** Não manda aviso de madrugada: só a partir desta hora no fuso da pessoa. */
    static final int HORA_MINIMA = 8;
    private static final ZoneId FUSO_PADRAO = ZoneId.of("America/Sao_Paulo");

    private final JdbcTemplate jdbc;
    private final EmailService email;
    private final NotificationService avisos;
    private final Clock clock;

    LembretesService(JdbcTemplate jdbc, EmailService email, NotificationService avisos, Clock clock) {
        this.jdbc = jdbc;
        this.email = email;
        this.avisos = avisos;
        this.clock = clock;
    }

    public LembreteConfig config(UUID userId) {
        List<LembreteConfig> salvas = jdbc.query("select ativo, dias_antes, intervalo_dias, no_dia, por_email, no_painel "
                + "from lembrete_pagamento where user_id = ?", (rs, n) -> new LembreteConfig(rs.getBoolean(1), rs.getInt(2),
                        rs.getInt(3), rs.getBoolean(4), rs.getBoolean(5), rs.getBoolean(6)), userId);
        return salvas.isEmpty() ? LembreteConfig.PADRAO : salvas.getFirst();
    }

    public LembreteConfig salvar(UUID userId, LembreteConfig c) {
        Timestamp agora = Timestamp.from(clock.instant());
        int n = jdbc.update("update lembrete_pagamento set ativo = ?, dias_antes = ?, intervalo_dias = ?, no_dia = ?, por_email = ?, "
                + "no_painel = ?, atualizado_em = ? where user_id = ?", c.ativo(), c.diasAntes(), c.intervaloDias(), c.noDia(),
                c.porEmail(), c.noPainel(), agora, userId);
        if (n == 0) {
            jdbc.update("insert into lembrete_pagamento (user_id, ativo, dias_antes, intervalo_dias, no_dia, por_email, no_painel, "
                    + "atualizado_em) values (?, ?, ?, ?, ?, ?, ?, ?)", userId, c.ativo(), c.diasAntes(), c.intervaloDias(),
                    c.noDia(), c.porEmail(), c.noPainel(), agora);
        }
        return config(userId);
    }

    private record Alvo(UUID userId, Instant fim, String origem, boolean renova, String plano, String email, String nome,
            String locale, String fuso, boolean emailConfirmado) {
    }

    /** Uma passada: avisa quem tem pagamento ou fim de plano chegando. Devolve quantos avisos saíram. */
    public int rodar() {
        return rodar(clock.instant());
    }

    int rodar(Instant agora) {
        List<Alvo> alvos = jdbc.query("select a.user_id, a.fim, a.origem, a.assinatura_externa, a.renovacao_cancelada_em, a.plano, "
                + "u.email, u.first_name, u.display_name, u.locale, u.time_zone, u.email_verified_at from assinatura a "
                + "join app_user u on u.id = a.user_id where a.fim is not null and a.fim > ? and a.fim < ?",
                (rs, n) -> new Alvo(rs.getObject(1, UUID.class), instante(rs.getObject(2)), rs.getString(3),
                        "PAGA".equals(rs.getString(3)) && rs.getString(4) != null && rs.getObject(5) == null,
                        nomePlano(rs.getString(6)), rs.getString(7), cumprimento(rs.getString(8), rs.getString(9)), rs.getString(10),
                        rs.getString(11), rs.getObject(12) != null),
                Timestamp.from(agora.minus(Duration.ofDays(1))), Timestamp.from(agora.plus(Duration.ofDays(32))));
        int enviados = 0;
        for (Alvo alvo : alvos) {
            try {
                enviados += avisar(alvo, agora) ? 1 : 0;
            } catch (RuntimeException ex) {
                LOG.warn("Falha num aviso de pagamento: {}", ex.getClass().getSimpleName());
            }
        }
        return enviados;
    }

    private boolean avisar(Alvo alvo, Instant agora) {
        ZoneId fuso = fuso(alvo.fuso());
        if (agora.atZone(fuso).getHour() < HORA_MINIMA) {
            return false;
        }
        LocalDate hoje = agora.atZone(fuso).toLocalDate();
        LocalDate vencimento = alvo.fim().atZone(fuso).toLocalDate();
        LembreteConfig c = config(alvo.userId());
        long faltam = RegraLembrete.diasParaAvisar(c, hoje, vencimento);
        if (faltam < 0 || (!c.porEmail() && !c.noPainel())) {
            return false;
        }
        try {
            jdbc.update("insert into lembrete_pagamento_envio (user_id, vencimento, dia) values (?, ?, ?)", alvo.userId(),
                    vencimento, hoje);
        } catch (DuplicateKeyException jaAvisado) {
            return false;
        }
        Caso caso = "TESTE".equals(alvo.origem()) ? Caso.TESTE : alvo.renova() ? Caso.RENOVA : Caso.VENCE;
        Texto t = TextosLembrete.texto(caso, faltam, alvo.plano(), vencimento, alvo.locale());
        entregar(alvo.userId(), alvo.email(), alvo.nome(), alvo.locale(), alvo.emailConfirmado(), c, t,
                "plano:" + vencimento + ":" + hoje, faltam == 0 ? NotificationPriority.HIGH : NotificationPriority.MEDIUM,
                alvo.fim(), true);
        return true;
    }

    /** Depois de cancelar: avisa (e-mail e painel, mesmo com os lembretes desligados) até quando o plano vale. */
    public void avisarCancelamento(UUID userId, Instant fim) {
        if (fim == null) {
            return;
        }
        jdbc.query("select u.email, u.first_name, u.display_name, u.locale, u.time_zone, u.email_verified_at, a.plano from app_user u "
                + "join assinatura a on a.user_id = u.id where u.id = ?", rs -> {
                    String locale = rs.getString(4);
                    LocalDate dia = fim.atZone(fuso(rs.getString(5))).toLocalDate();
                    Texto t = TextosLembrete.texto(Caso.CANCELADO, 0, nomePlano(rs.getString(7)), dia, locale);
                    LembreteConfig sempre = new LembreteConfig(true, 0, 1, true, true, true);
                    entregar(userId, rs.getString(1), cumprimento(rs.getString(2), rs.getString(3)), locale, rs.getObject(6) != null, sempre, t,
                            "plano-cancelado:" + fim.getEpochSecond(), NotificationPriority.HIGH, fim, false);
                }, userId);
    }

    private void entregar(UUID userId, String para, String nome, String locale, boolean emailConfirmado, LembreteConfig c,
            Texto t, String chave, NotificationPriority prioridade, Instant fim, boolean comRodape) {
        // E-mail só para endereço confirmado: o teste grátis começa sem confirmação e não pode virar spam para terceiros.
        if (c.porEmail() && emailConfirmado && para != null) {
            email.enviarPronto(TextosLembrete.email(para, nome, locale, t, email.urlBase() + "/plano", comRodape));
        }
        if (c.noPainel()) {
            avisos.record(userId, new NotificationDraft(TOPICO, NotificationType.PLAN_REMINDER, prioridade, chave, null, null,
                    null, null, t.assunto(), null, t.frase(), fim, null, null));
        }
    }

    /** Nome digitado (inteiro, ex.: "Ana Paula"); conta antiga sem nome separado cai na primeira palavra. */
    static String cumprimento(String primeiro, String completo) {
        if (primeiro != null && !primeiro.isBlank()) {
            return primeiro.strip();
        }
        return completo == null || completo.isBlank() ? "" : completo.strip().split("\\s+")[0];
    }

    static String nomePlano(String plano) {
        if (plano == null || plano.isEmpty()) {
            return "";
        }
        return plano.charAt(0) + plano.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private static ZoneId fuso(String fuso) {
        if (fuso == null || fuso.isBlank() || "UTC".equals(fuso)) {
            return FUSO_PADRAO;
        }
        try {
            return ZoneId.of(fuso);
        } catch (DateTimeException ex) {
            return FUSO_PADRAO;
        }
    }

    /** O PostgreSQL devolve Timestamp e o H2 dos testes devolve OffsetDateTime. */
    private static Instant instante(Object valor) {
        if (valor instanceof Timestamp ts) {
            return ts.toInstant();
        }
        if (valor instanceof OffsetDateTime odt) {
            return odt.toInstant();
        }
        return (Instant) valor;
    }
}
