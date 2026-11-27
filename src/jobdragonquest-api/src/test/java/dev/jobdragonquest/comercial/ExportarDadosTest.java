package dev.jobdragonquest.comercial;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import dev.jobdragonquest.identity.Role;
import dev.jobdragonquest.identity.UserAccount;

/** Baixar todos os meus dados (#265). */
class ExportarDadosTest extends ComercialTestSupport {

    private byte[] exportar(String token, String senha, int esperado) throws Exception {
        return mvc.perform(auth(post("/api/v1/me/exportar"), token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + senha + "\"}")).andExpect(status().is(esperado)).andReturn().getResponse().getContentAsByteArray();
    }

    private static Map<String, String> abrir(byte[] zip) throws Exception {
        Map<String, String> entradas = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry()) {
                assertThat(e.getName()).doesNotContain("..").doesNotStartWith("/");
                entradas.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entradas;
    }

    @Test
    void zipTrazTudoDaPessoaESoDela() throws Exception {
        Conta pessoa = conta(Role.USER);
        Conta outra = conta(Role.USER);
        Conta admin = conta(Role.ADMIN);
        String outraEmail = read(getJson(outra.token(), "/api/v1/me"), "$.email");
        String perfil = read(postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        postJson(outra.token(), "/api/v1/profiles", JAVA_PROFILE.replace("Desenvolvedora Java", "Perfil da Outra")).andExpect(status().isCreated());
        var arquivo = new MockMultipartFile("file", "../../etc/curriculo.txt", "text/plain", "meu curriculo".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/v1/profiles/" + perfil + "/documents").file(arquivo).param("kind", "RESUME")
                .header("Authorization", "Bearer " + pessoa.token())).andExpect(status().isCreated());
        postJson(pessoa.token(), "/api/v1/suporte/chamados", "{\"assunto\":\"DUVIDA\",\"titulo\":\"Ajuda\",\"mensagem\":\"Como funciona?\"}")
                .andExpect(status().isCreated());
        postJson(admin.token(), "/api/v1/admin/contas/" + pessoa.id() + "/cortesia", "{\"plano\":\"PRO\",\"motivo\":\"teste\"}")
                .andExpect(status().isOk());
        postJson(pessoa.token(), "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}").andExpect(status().isCreated());

        exportar(pessoa.token(), "senha-errada-123", 400);
        byte[] zip = mvc.perform(auth(post("/api/v1/me/exportar"), pessoa.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + PASSWORD + "\"}")).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsByteArray();
        Map<String, String> e = abrir(zip);

        assertThat(e).containsKeys("LEIA-ME.txt", "dados/conta.json", "dados/perfis.json", "dados/perfis_skill.json", "dados/documentos.json",
                "dados/plano.json", "dados/conversas_com_a_equipe.json", "dados/conversas_mensagens.json", "dados/tokens_pessoais.json");
        assertThat(e.get("dados/perfis.json")).contains("Desenvolvedora Java").doesNotContain("Perfil da Outra");
        assertThat(e.get("dados/plano.json")).contains("PRO").doesNotContain("concedida_por");
        assertThat(e.get("dados/conversas_mensagens.json")).contains("Como funciona?");
        String tudo = String.join("\n", e.values());
        assertThat(tudo).doesNotContain("password_hash").doesNotContain("token_hash").doesNotContain("code_hash")
                .doesNotContain(outraEmail).doesNotContain(PASSWORD).doesNotContain("$argon2");
        assertThat(e.keySet()).anyMatch(k -> k.startsWith("arquivos/") && k.endsWith("curriculo.txt"));
        assertThat(e.entrySet()).anyMatch(x -> x.getKey().startsWith("arquivos/") && x.getValue().equals("meu curriculo"));

        exportar(pessoa.token(), PASSWORD, 429);
    }

    private static long temporarios() throws Exception {
        try (var arquivos = java.nio.file.Files.list(java.nio.file.Path.of(System.getProperty("java.io.tmpdir")))) {
            return arquivos.filter(p -> p.getFileName().toString().startsWith("jdq-export-")).count();
        }
    }

    @Test
    void arquivosVaoAosPedacosEOTemporarioSomeDepois() throws Exception {
        Conta pessoa = conta(Role.USER);
        String perfil = read(postJson(pessoa.token(), "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        for (String conteudo : new String[] {"versao um", "versao dois"}) {
            var arquivo = new MockMultipartFile("file", "curriculo.txt", "text/plain", conteudo.getBytes(StandardCharsets.UTF_8));
            mvc.perform(multipart("/api/v1/profiles/" + perfil + "/documents").file(arquivo).param("kind", "RESUME")
                    .header("Authorization", "Bearer " + pessoa.token())).andExpect(status().isCreated());
        }
        long antes = temporarios();
        Map<String, String> e = abrir(exportar(pessoa.token(), PASSWORD, 200));
        assertThat(e.entrySet().stream().filter(x -> x.getKey().startsWith("arquivos/")).map(Map.Entry::getValue))
                .containsExactlyInAnyOrder("versao um", "versao dois");
        assertThat(e.get("dados/documentos.json")).contains("curriculo.txt").contains("sha256");
        assertThat(temporarios()).as("ZIP temporário apagado depois do envio").isLessThanOrEqualTo(antes);
    }

    @Test
    void contaSuspensaAindaBaixaOsDadosETokenPessoalNao() throws Exception {
        Conta pessoa = conta(Role.USER);
        String pessoal = read(postJson(pessoa.token(), "/api/v1/tokens", "{\"name\":\"mcp\",\"days\":30}"), "$.value");
        exportar(pessoal, PASSWORD, 403);
        UserAccount user = users.findById(pessoa.id()).orElseThrow();
        user.suspend("Revisão", null, Instant.now());
        users.save(user);
        assertThat(abrir(exportar(pessoa.token(), PASSWORD, 200))).containsKey("dados/conta.json");
        getJson(pessoa.token(), "/api/v1/me/armazenamento").andExpect(status().isOk());
    }
}
