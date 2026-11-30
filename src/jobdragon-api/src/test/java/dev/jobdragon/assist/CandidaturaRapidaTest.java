package dev.jobdragon.assist;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

import dev.jobdragon.ApiTestSupport;

/** Candidatura em um clique: prepara a vaga para a extensão e guarda as respostas digitadas pela pessoa. */
class CandidaturaRapidaTest extends ApiTestSupport {

    private static final String URL = "https://empresa.test/vagas/um-clique";

    private String vaga(String token, String url) throws Exception {
        return read(postJson(token, "/api/v1/jobs", """
                {"source":"MANUAL","url":"%s","company":"Um Clique SA","title":"Desenvolvedora Java","workMode":"REMOTE"}"""
                .formatted(url)).andExpect(status().isCreated()), "$.id");
    }

    @Test
    void prepararCriaCandidaturaPreparadaComOMelhorPerfilESemDuplicar() throws Exception {
        String token = newUser();
        String perfil = read(postJson(token, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        String jobId = vaga(token, URL);

        String app = read(postJson(token, "/api/v1/assist/candidatar", "{\"jobId\":\"" + jobId + "\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(URL)).andExpect(jsonPath("$.jaEnviada").value(false)), "$.applicationId");
        getJson(token, "/api/v1/applications/" + app).andExpect(jsonPath("$.application.state").value("PREPARED"))
                .andExpect(jsonPath("$.application.profileId").value(perfil));
        postJson(token, "/api/v1/assist/candidatar", "{\"jobId\":\"" + jobId + "\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationId").value(app));
    }

    @Test
    void outraContaNaoPrepara() throws Exception {
        String dona = newUser();
        postJson(dona, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated());
        String jobId = vaga(dona, URL);
        String intrusa = newUser();
        postJson(intrusa, "/api/v1/assist/candidatar", "{\"jobId\":\"" + jobId + "\"}").andExpect(status().isNotFound());
    }

    @Test
    void respostasDigitadasViramRespostasProntasSemRepetirESemDadoSensivel() throws Exception {
        String token = newUser();
        String perfil = read(postJson(token, "/api/v1/profiles", JAVA_PROFILE).andExpect(status().isCreated()), "$.id");
        String jobId = vaga(token, URL);
        postJson(token, "/api/v1/assist/candidatar", "{\"jobId\":\"" + jobId + "\"}").andExpect(status().isOk());

        postJson(token, "/api/v1/assist/respostas-aprendidas", """
                {"url":"%s","respostas":[
                  {"pergunta":"Por que você quer trabalhar aqui?","resposta":"Gosto do produto."},
                  {"pergunta":"Qual o seu CPF?","resposta":"123"},
                  {"pergunta":"por que você quer trabalhar aqui?","resposta":"repetida"}]}""".formatted(URL))
                .andExpect(status().isOk()).andExpect(jsonPath("$.guardadas").value(1));
        getJson(token, "/api/v1/profiles/" + perfil)
                .andExpect(jsonPath("$.answers[*].question").value(Matchers.hasItem("Por que você quer trabalhar aqui?")))
                .andExpect(jsonPath("$.answers[*].question").value(Matchers.not(Matchers.hasItem("Qual o seu CPF?"))));

        postJson(token, "/api/v1/assist/respostas-aprendidas", """
                {"url":"%s","respostas":[{"pergunta":"Por que você quer trabalhar aqui?","resposta":"de novo"}]}""".formatted(URL))
                .andExpect(status().isOk()).andExpect(jsonPath("$.guardadas").value(0));
    }

    @Test
    void comprovanteDeDeficienciaPrecisaSerLaudoDaPropriaConta() throws Exception {
        String token = newUser();
        String corpo = JAVA_PROFILE.substring(0, JAVA_PROFILE.lastIndexOf('}'))
                + ",\"options\":{\"disabilityTypes\":[\"ADHD\"],\"disabilityProofDocumentId\":\"00000000-0000-4000-8000-000000000001\"}}";
        postJson(token, "/api/v1/profiles", corpo).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_document"));
        String semComprovante = JAVA_PROFILE.substring(0, JAVA_PROFILE.lastIndexOf('}')) + ",\"options\":{\"disabilityTypes\":[\"ADHD\",\"VISUAL\"]}}";
        String perfil = read(postJson(token, "/api/v1/profiles", semComprovante).andExpect(status().isCreated()), "$.id");
        getJson(token, "/api/v1/profiles/" + perfil).andExpect(jsonPath("$.options.disabilityTypes.length()").value(2));
    }
}
