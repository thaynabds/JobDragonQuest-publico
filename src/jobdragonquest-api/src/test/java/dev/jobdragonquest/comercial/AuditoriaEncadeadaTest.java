package dev.jobdragonquest.comercial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.jobdragonquest.audit.AuditChainVerifier;
import dev.jobdragonquest.identity.Role;

/** Auditoria encadeada por hash (#265). */
class AuditoriaEncadeadaTest extends ComercialTestSupport {

    @Autowired
    AuditChainVerifier verifier;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void cadeiaIntegraPassaEAlteracaoOuRemocaoSaoAcusadas() throws Exception {
        conta(Role.USER);
        conta(Role.USER);
        assertThat(verifier.verify().ok()).isTrue();

        Map<String, Object> alvo = jdbc.queryForMap("select * from audit_log where seq is not null order by seq desc limit 1 offset 1");
        long seq = ((Number) alvo.get("seq")).longValue();
        jdbc.update("update audit_log set details = 'adulterado' where seq = ?", seq);
        var alterada = verifier.verify();
        assertThat(alterada.ok()).isFalse();
        assertThat(alterada.brokenAtSeq()).isEqualTo(seq);
        assertThat(alterada.problem()).contains("alterado");
        jdbc.update("update audit_log set details = ? where seq = ?", alvo.get("details"), seq);
        assertThat(verifier.verify().ok()).isTrue();

        jdbc.update("delete from audit_log where seq = ?", seq);
        var removida = verifier.verify();
        assertThat(removida.ok()).isFalse();
        assertThat(removida.brokenAtSeq()).isEqualTo(seq);
        jdbc.update("insert into audit_log (id, user_id, action, entity_type, entity_id, details, created_at, seq, prev_hash, hash) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", alvo.get("id"), alvo.get("user_id"), alvo.get("action"), alvo.get("entity_type"),
                alvo.get("entity_id"), alvo.get("details"), alvo.get("created_at"), alvo.get("seq"), alvo.get("prev_hash"), alvo.get("hash"));
        assertThat(verifier.verify().ok()).isTrue();
    }

    @Test
    void registrosSimultaneosNaoQuebramACadeia() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<Conta>> contas = new ArrayList<>();
            for (int i = 0; i < 16; i++) {
                contas.add(pool.submit(() -> conta(Role.USER)));
            }
            for (Future<Conta> f : contas) {
                f.get();
            }
        } finally {
            pool.shutdown();
        }
        var resultado = verifier.verify();
        assertThat(resultado.ok()).as(resultado.problem()).isTrue();
        assertThat(resultado.checked()).isEqualTo(resultado.headSeq());
    }

    @Test
    void soOAcessoTotalVeAVerificacao() throws Exception {
        Conta dono = conta(Role.OWNER);
        Conta admin = conta(Role.ADMIN);
        getJson(admin.token(), "/api/v1/admin/auditoria/verificar").andExpect(status().isForbidden());
        getJson(dono.token(), "/api/v1/admin/auditoria/verificar").andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true)).andExpect(jsonPath("$.headHash").isString());
    }
}
