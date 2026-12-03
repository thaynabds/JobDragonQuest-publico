package dev.jobdragon.privacy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import dev.jobdragon.email.Email;

class MensagemInatividadeTest {

    private static final Instant ULTIMO_ACESSO = Instant.parse("2026-09-01T12:00:00Z");

    @Test
    void assunto_em_portugues_diz_os_dias_que_faltam() {
        Email e = MensagemInatividade.montar("ana@example.com", "Ana Paula", "pt-BR", 10, ULTIMO_ACESSO, "https://jobdragon.works/entrar");
        assertEquals("Sua conta do Job Dragon será excluída em 10 dias", e.assunto());
        assertEquals("ana@example.com", e.para());
        assertTrue(e.texto().contains("30/11/2026"), "data da exclusão (ultimo acesso + 90 dias)");
        assertTrue(e.texto().contains("https://jobdragon.works/entrar"));
        assertTrue(e.texto().startsWith("Olá, Ana!"));
    }

    @Test
    void assunto_no_singular_e_em_ingles_para_outros_idiomas() {
        Email e = MensagemInatividade.montar("ana@example.com", null, "en", 1, ULTIMO_ACESSO, "https://jobdragon.works/entrar");
        assertEquals("Your Job Dragon account will be deleted in 1 day", e.assunto());
        assertTrue(e.texto().contains("2026-11-30"));
    }

    @Test
    void escapa_o_nome_no_html() {
        Email e = MensagemInatividade.montar("ana@example.com", "<script>x</script>", "pt-BR", 5, ULTIMO_ACESSO, "https://jobdragon.works/entrar");
        assertTrue(!e.html().contains("<script>x</script>"));
    }
}
