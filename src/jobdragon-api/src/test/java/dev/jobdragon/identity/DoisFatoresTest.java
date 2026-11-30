package dev.jobdragon.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import dev.jobdragon.ApiTestSupport;

/** Login em duas etapas (#285): só o código certo abre sessão, desafio queima, reserva vale uma vez, segredo protegido. */
class DoisFatoresTest extends ApiTestSupport {

    @Autowired
    private JdbcTemplate jdbc;

    private record Conta(String email, String token, UUID id) {
    }

    private Conta conta() throws Exception {
        String email = "dois-fatores-" + UUID.randomUUID() + "@teste.dev";
        String body = mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"displayName\":\"Teste\"}")).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");
        UUID id = UUID.fromString(read(getJson(token, "/api/v1/me"), "$.id"));
        return new Conta(email, token, id);
    }

    private static byte[] base32(String texto) {
        String alfabeto = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int buffer = 0;
        int bits = 0;
        for (char c : texto.replace(" ", "").toUpperCase(Locale.ROOT).toCharArray()) {
            buffer = (buffer << 5) | alfabeto.indexOf(c);
            bits += 5;
            if (bits >= 8) {
                out.write((buffer >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }
        return out.toByteArray();
    }

    private static String codigo(byte[] segredo, long deslocamento) {
        return Totp.codigo(segredo, Totp.passo(Instant.now()) + deslocamento, Totp.DIGITOS);
    }

    /** Liga o 2FA pelo fluxo real e devolve o segredo e os códigos de reserva. */
    private Object[] ativar(Conta c) throws Exception {
        postJson(c.token(), "/api/v1/me/2fa/iniciar", "{\"senha\":\"errada-errada-123\"}").andExpect(status().isBadRequest());
        String chave = read(postJson(c.token(), "/api/v1/me/2fa/iniciar", "{\"senha\":\"" + PASSWORD + "\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.uri").value(org.hamcrest.Matchers.startsWith("otpauth://totp/Job%20Dragon"))), "$.chave");
        byte[] segredo = base32(chave);
        postJson(c.token(), "/api/v1/me/2fa/ativar", "{\"codigo\":\"000000\"}").andExpect(status().isBadRequest());
        String resposta = postJson(c.token(), "/api/v1/me/2fa/ativar", "{\"codigo\":\"" + codigo(segredo, -1) + "\"}").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> reservas = JsonPath.read(resposta, "$.codigos");
        assertThat(reservas).hasSize(10).allMatch(r -> r.matches("[a-z0-9]{5}-[a-z0-9]{5}"));
        return new Object[] {segredo, reservas, chave};
    }

    private MvcResult login(Conta c) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + c.email() + "\",\"password\":\"" + PASSWORD + "\"}")).andExpect(status().isOk()).andReturn();
    }

    private String desafio(Conta c) throws Exception {
        MvcResult r = login(c);
        assertThat(r.getResponse().getHeaders("Set-Cookie")).as("primeira etapa não abre sessão").isEmpty();
        String body = r.getResponse().getContentAsString();
        assertThat(body).doesNotContain("accessToken");
        assertThat((Boolean) JsonPath.read(body, "$.segundoFator")).isTrue();
        return JsonPath.read(body, "$.desafio");
    }

    private org.springframework.test.web.servlet.ResultActions segundaEtapa(String desafio, String codigo) throws Exception {
        return mvc.perform(post("/api/v1/auth/2fa").contentType(MediaType.APPLICATION_JSON)
                .content("{\"desafio\":\"" + desafio + "\",\"codigo\":\"" + codigo + "\"}"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void loginEmDuasEtapasSoAbreSessaoComOCodigoCerto() throws Exception {
        Conta c = conta();
        Object[] a = ativar(c);
        byte[] segredo = (byte[]) a[0];
        List<String> reservas = (List<String>) a[1];
        String chave = (String) a[2];

        String gravado = jdbc.queryForObject("select totp_secret from app_user where id = ?", String.class, c.id());
        assertThat(gravado).startsWith("v1:").doesNotContain(chave.replace(" ", ""));

        String d1 = desafio(c);
        segundaEtapa(d1, "123456").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_two_factor_code"));
        String atual = codigo(segredo, 0);
        segundaEtapa(d1, atual).andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").exists())
                .andExpect(header().exists("Set-Cookie"));
        segundaEtapa(d1, codigo(segredo, 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_challenge"));

        String d2 = desafio(c);
        segundaEtapa(d2, atual).andExpect(status().isBadRequest());

        segundaEtapa(desafio(c), reservas.get(0).toUpperCase(Locale.ROOT)).andExpect(status().isOk());
        segundaEtapa(desafio(c), reservas.get(0)).andExpect(status().isBadRequest());

        segundaEtapa("desafio-inventado", codigo(segredo, 0)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_challenge"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void cincoCodigosErradosQueimamODesafioEBloqueiamAConta() throws Exception {
        Conta c = conta();
        Object[] a = ativar(c);
        List<String> reservas = (List<String>) a[1];
        String d = desafio(c);
        for (int i = 0; i < TwoFactorService.MAX_TENTATIVAS; i++) {
            segundaEtapa(d, "000000").andExpect(status().isBadRequest());
        }
        segundaEtapa(d, reservas.get(0)).andExpect(jsonPath("$.code").value("invalid_challenge"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + c.email() + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("account_locked"));
    }

    @Test
    void desafioVencidoNaoAbreSessao() throws Exception {
        Conta c = conta();
        byte[] segredo = (byte[]) ativar(c)[0];
        String d = desafio(c);
        jdbc.update("update login_challenge set expires_at = ? where user_id = ?", java.sql.Timestamp.from(Instant.now().minusSeconds(1)), c.id());
        segundaEtapa(d, codigo(segredo, 1)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("invalid_challenge"));
    }

    @Test
    void ativarDerrubaAsSessoesETokenPessoalNaoMexeNoDoisFatores() throws Exception {
        Conta c = conta();
        String pessoal = read(postJson(c.token(), "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}"), "$.value");
        postJson(pessoal, "/api/v1/me/2fa/iniciar", "{\"senha\":\"" + PASSWORD + "\"}").andExpect(status().isForbidden());
        ativar(c);
        Long abertas = jdbc.queryForObject("select count(*) from refresh_token where user_id = ? and revoked_at is null", Long.class, c.id());
        assertThat(abertas).as("sessões abertas só com senha são encerradas").isZero();
        getJson(c.token(), "/api/v1/me").andExpect(jsonPath("$.twoFactorEnabled").value(true)).andExpect(jsonPath("$.twoFactorRequired").value(false));
    }

    @Test
    void segredoNaoVaiNoZipDeDadosEPessoaComumPodeDesligar() throws Exception {
        Conta c = conta();
        Object[] a = ativar(c);
        byte[] segredo = (byte[]) a[0];
        String chave = ((String) a[2]).replace(" ", "");
        byte[] zip = mvc.perform(auth(post("/api/v1/me/exportar"), c.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + PASSWORD + "\"}")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        StringBuilder tudo = new StringBuilder();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry()) {
                tudo.append(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        assertThat(tudo.toString()).doesNotContain(chave).doesNotContain("totp_secret").doesNotContain("v1:");

        postJson(c.token(), "/api/v1/me/2fa/desativar", "{\"senha\":\"" + PASSWORD + "\",\"codigo\":\"000000\"}").andExpect(status().isBadRequest());
        postJson(c.token(), "/api/v1/me/2fa/desativar", "{\"senha\":\"" + PASSWORD + "\",\"codigo\":\"" + codigo(segredo, 1) + "\"}")
                .andExpect(status().isOk());
        assertThat(login(c).getResponse().getContentAsString()).as("sem 2FA, o login volta a abrir a sessão direto").contains("accessToken");
    }
}
