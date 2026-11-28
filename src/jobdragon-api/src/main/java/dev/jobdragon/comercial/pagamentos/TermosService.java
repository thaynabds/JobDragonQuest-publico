package dev.jobdragon.comercial.pagamentos;

import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.audit.AuditService;
import dev.jobdragon.common.error.DomainException;

/** Aceite dos Termos de Uso e da Política de Privacidade, por versão. Sem aceite da versão atual, não há cobrança. */
@Service
public class TermosService {

    private final JdbcTemplate jdbc;
    private final PagamentosProperties props;
    private final AuditService audit;
    private final Clock clock;

    TermosService(JdbcTemplate jdbc, PagamentosProperties props, AuditService audit, Clock clock) {
        this.jdbc = jdbc;
        this.props = props;
        this.audit = audit;
        this.clock = clock;
    }

    public String versaoAtual() {
        return props.legal().versao();
    }

    public boolean aceitou(UUID userId) {
        Integer n = jdbc.queryForObject("select count(*) from aceite_termos where user_id = ? and versao = ?", Integer.class, userId, versaoAtual());
        return n != null && n > 0;
    }

    /** Só aceita a versão que está no ar: uma versão antiga ou inventada não conta. */
    @Transactional
    public void aceitar(UUID userId, String versao) {
        if (!versaoAtual().equals(versao)) {
            throw DomainException.conflict("terms_outdated", "Os Termos mudaram. Leia a versão atual antes de aceitar.");
        }
        if (aceitou(userId)) {
            return;
        }
        jdbc.update("insert into aceite_termos (id, user_id, versao, aceito_em) values (?, ?, ?, ?)", UUID.randomUUID(), userId, versao,
                Timestamp.from(clock.instant()));
        audit.record(userId, "termos.aceitos", "user", userId, "versão " + versao);
    }

    void exigirAceite(UUID userId) {
        if (!aceitou(userId)) {
            throw DomainException.conflict("terms_required", "Aceite os Termos de Uso e a Política de Privacidade antes de pagar.");
        }
    }
}
