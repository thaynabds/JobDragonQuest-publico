package dev.jobdragon.email;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Cada idioma de IdiomaEmail tem textos completos e sem sobras de modelo (#idiomas). */
class IdiomaEmailTest {

    @Test
    void codigosEIndiceCobremOsDezIdiomas() {
        assertThat(IdiomaEmail.CODIGOS).containsExactly("pt", "en", "es", "fr", "zh", "hi", "ar", "bn", "id", "ur");
        assertThat(IdiomaEmail.indice(null)).isZero();
        assertThat(IdiomaEmail.indice("pt-BR")).isZero();
        assertThat(IdiomaEmail.indice("zh-Hant-TW")).isEqualTo(4);
        assertThat(IdiomaEmail.indice("ur")).isEqualTo(9);
        assertThat(IdiomaEmail.indice("it")).as("idioma sem texto cai no inglês").isEqualTo(1);
    }

    @Test
    void mensagensDeTodosOsIdiomasSaoCompletas() {
        for (String codigo : IdiomaEmail.CODIGOS) {
            for (Mensagens.Tipo tipo : Mensagens.Tipo.values()) {
                Email e = Mensagens.montar(tipo, codigo, "a@b.dev", "Ana", tipo == Mensagens.Tipo.SENHA_ALTERADA ? null : "https://jobdragon.works/x");
                assertThat(e.assunto()).as(codigo + " " + tipo).isNotBlank();
                assertThat(e.texto()).as(codigo + " " + tipo).doesNotContain("{").contains("Ana").contains("Job Dragon");
                assertThat(e.html()).as(codigo + " " + tipo).doesNotContain("{");
            }
        }
    }
}
