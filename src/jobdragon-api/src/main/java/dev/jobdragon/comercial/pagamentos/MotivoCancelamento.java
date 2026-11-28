package dev.jobdragon.comercial.pagamentos;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.validation.constraints.Size;

/** Por que a pessoa cancelou. Tudo opcional: cancelar nunca depende de responder. */
@Service
class MotivoCancelamento {

    enum Motivo {
        PRECO,
        SEM_DINHEIRO,
        FORMAS_PAGAMENTO,
        NAO_VI_RESULTADO,
        ARRUMEI_EMPREGO,
        OUTRO
    }

    enum OndeEmprego {
        JOB_DRAGON,
        OUTRO_SITE,
        INDICACAO,
        OUTRO
    }

    /** Corpo do cancelamento. Textos livres limitados; o painel exibe escapado (React) e o banco recebe por parâmetro. */
    record Resposta(Motivo motivo, @Size(max = 1000) String comentario, OndeEmprego ondeEmprego,
            @Size(max = 1000) String detalheEmprego) {
    }

    private final JdbcTemplate jdbc;
    private final Clock clock;

    MotivoCancelamento(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    void registrar(UUID userId, Resposta r) {
        if (r == null || r.motivo() == null) {
            return;
        }
        boolean emprego = r.motivo() == Motivo.ARRUMEI_EMPREGO;
        jdbc.update("insert into cancelamento_motivo (id, user_id, motivo, comentario, onde_emprego, detalhe_emprego, criado_em) "
                + "values (?, ?, ?, ?, ?, ?, ?)", UUID.randomUUID(), userId, r.motivo().name(), limpo(r.comentario()),
                emprego && r.ondeEmprego() != null ? r.ondeEmprego().name() : null, emprego ? limpo(r.detalheEmprego()) : null,
                Timestamp.from(clock.instant()));
    }

    private static String limpo(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        // Tira caracteres de controle (menos quebra de linha) para não sujar relatórios e logs de quem ler depois.
        return texto.strip().replaceAll("[\\p{Cntrl}&&[^\\n]]", "");
    }
}
