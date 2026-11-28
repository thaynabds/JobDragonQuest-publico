package dev.jobdragon.comercial.planos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import dev.jobdragon.comercial.ComercialTestSupport;
import dev.jobdragon.identity.Role;

/** Limites de cada plano conferidos no servidor (#275), iguais aos da página de vendas. */
class LimitesPlanoTest extends ComercialTestSupport {

    @Autowired
    private PlanosService planos;

    @Autowired
    private JdbcTemplate jdbc;

    private Conta noPlano(Plano plano) throws Exception {
        Conta c = conta(Role.USER);
        planos.registrarPagamento(c.id(), plano, Provedor.MERCADO_PAGO, null, 1, null);
        return c;
    }

    private String vaga(String token, String n) throws Exception {
        return read(postJson(token, "/api/v1/jobs", """
                {"source":"MANUAL","url":"https://limites.test/%s","company":"Empresa %s","title":"Dev Java"}""".formatted(n, n))
                .andExpect(status().isCreated()), "$.id");
    }

    @Test
    void perfisPorPlanoEEquipeSemLimite() throws Exception {
        Conta essencial = noPlano(Plano.ESSENCIAL);
        postJson(essencial.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());
        postJson(essencial.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", "Segundo"))
                .andExpect(status().isPaymentRequired()).andExpect(jsonPath("$.code").value("plan_limit"));

        Conta pro = noPlano(Plano.PRO);
        for (String nome : new String[] {"Um", "Dois", "Tres"}) {
            postJson(pro.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", nome)).andExpect(status().isCreated());
        }
        postJson(pro.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", "Quatro")).andExpect(status().isPaymentRequired());

        Conta elite = noPlano(Plano.ELITE);
        for (String nome : new String[] {"A", "B", "C", "D"}) {
            postJson(elite.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", nome)).andExpect(status().isCreated());
        }
        Conta suporte = conta(Role.SUPPORT);
        jdbc.update("delete from assinatura where user_id = ?", suporte.id());
        for (String nome : new String[] {"A", "B"}) {
            postJson(suporte.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", nome)).andExpect(status().isCreated());
        }
    }

    @Test
    void essencialMontaCurriculoPara30VagasPorMesERevisitarNaoConta() throws Exception {
        Conta c = noPlano(Plano.ESSENCIAL);
        String perfil = read(postJson(c.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        String v1 = vaga(c.token(), "a-" + UUID.randomUUID());
        String v2 = vaga(c.token(), "b-" + UUID.randomUUID());
        String mes = YearMonth.now(ZoneOffset.UTC).toString();
        for (int i = 0; i < 29; i++) {
            jdbc.update("insert into uso_curriculo_vaga (id, user_id, mes, job_id, criado_em) values (?, ?, ?, ?, ?)", UUID.randomUUID(), c.id(), mes,
                    UUID.randomUUID(), Timestamp.from(Instant.now()));
        }
        getJson(c.token(), "/api/v1/profiles/" + perfil + "/resume?jobId=" + v1).andExpect(status().isOk());
        getJson(c.token(), "/api/v1/profiles/" + perfil + "/cover-letter?jobId=" + v1).andExpect(status().isOk());
        getJson(c.token(), "/api/v1/profiles/" + perfil + "/resume?jobId=" + v1).andExpect(status().isOk());
        getJson(c.token(), "/api/v1/profiles/" + perfil + "/resume?jobId=" + v2).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.code").value("plan_limit"));
        getJson(c.token(), "/api/v1/profiles/" + perfil + "/resume").andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from uso_curriculo_vaga where user_id = ? and mes = ?", Long.class, c.id(), mes)).isEqualTo(30);
    }

    @Test
    void recursosDoProEDoEliteEFrequenciaDaBusca() throws Exception {
        Conta essencial = noPlano(Plano.ESSENCIAL);
        String perfil = read(postJson(essencial.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        getJson(essencial.token(), "/api/v1/career/salary").andExpect(status().isPaymentRequired());
        String v = vaga(essencial.token(), "e-" + UUID.randomUUID());
        getJson(essencial.token(), "/api/v1/jobs/" + v + "/interview?profileId=" + perfil).andExpect(status().isPaymentRequired());
        postJson(essencial.token(), "/api/v1/applications/batch/transitions", "{\"ids\":[\"" + UUID.randomUUID() + "\"],\"toState\":\"CLOSED\",\"evidence\":\"Vaga encerrada\"}")
                .andExpect(status().isPaymentRequired());
        postJson(essencial.token(), "/api/v1/sources/bulk", """
                {"profileIds":["%s"],"frequencyMinutes":15,"sources":[{"name":"Acme","kind":"GREENHOUSE","identifier":"acme"}]}""".formatted(perfil))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.created[0].frequencyMinutes").value(1440));

        Conta pro = noPlano(Plano.PRO);
        getJson(pro.token(), "/api/v1/career/salary").andExpect(status().isOk());
        postJson(pro.token(), "/api/v1/assist/envio-automatico", "{\"ativo\":true,\"avisoAceito\":true}")
                .andExpect(status().isPaymentRequired()).andExpect(jsonPath("$.code").value("plan_limit"));
        Conta elite = noPlano(Plano.ELITE);
        postJson(elite.token(), "/api/v1/assist/envio-automatico", "{\"ativo\":true,\"avisoAceito\":true}").andExpect(jsonPath("$.code").value("aprendizado_incompleto"));
    }
}
