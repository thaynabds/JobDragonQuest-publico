package dev.jobdragon.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.security.SecurityProperties;
import dev.jobdragon.settings.DocumentosPessoais.RegistroConselho;

/** Validação, máscara e cifra dos documentos pessoais. */
class DocumentosPessoaisTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    /** CPF de teste (sintético) com pontuação, montada aqui para o arquivo não ter um CPF formatado. */
    private static String pontuado(String digitos) {
        return digitos.substring(0, 3) + "." + digitos.substring(3, 6) + "." + digitos.substring(6, 9) + "-" + digitos.substring(9);
    }

    private static DocumentosPessoais vazio() {
        return new DocumentosPessoais(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null);
    }

    private static DocumentosPessoais cpf(String cpf) {
        DocumentosPessoais v = vazio();
        return new DocumentosPessoais(cpf, v.rgNumero(), null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null);
    }

    private static DocumentosPessoais outros(String pis, String cnh, String categoria, String titulo, String cns, List<RegistroConselho> conselhos) {
        return new DocumentosPessoais(null, null, null, null, null, null, null, null, null, null, null, null, null, null, cnh, categoria,
                null, titulo, "12", "345", pis, null, cns, conselhos);
    }

    @Test
    void aceitaCpfComOuSemPontuacaoERecusaDigitoErrado() {
        assertThat(DocumentosPessoais.validar(cpf(pontuado("11144477735")), HOJE).cpf()).isEqualTo("11144477735");
        assertThat(DocumentosPessoais.validar(cpf("11144477735"), HOJE).cpf()).isEqualTo("11144477735");
        assertThatThrownBy(() -> DocumentosPessoais.validar(cpf(pontuado("11144477734")), HOJE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(cpf(pontuado("11111111111")), HOJE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(cpf("1234"), HOJE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(cpf("<script>"), HOJE)).isInstanceOf(DomainException.class);
    }

    @Test
    void mensagemDeErroNuncaRepeteONumero() {
        assertThatThrownBy(() -> DocumentosPessoais.validar(cpf(pontuado("11144477734")), HOJE))
                .hasMessageNotContaining("444").hasMessageNotContaining("34");
    }

    @Test
    void normalizaRgCtpsPassaporteRnmEValidaUfPaisEData() {
        DocumentosPessoais d = DocumentosPessoais.validar(new DocumentosPessoais(null, "12.345.678-9", "sds", "pe", LocalDate.of(2015, 3, 10),
                "1234567", "0012", "PE", true, "fx 123456", "br", LocalDate.of(2030, 1, 1), "v123456-7", LocalDate.of(2031, 5, 1), null, null,
                null, null, null, null, null, null, null, null), HOJE);
        assertThat(d.rgNumero()).isEqualTo("123456789");
        assertThat(d.rgOrgaoEmissor()).isEqualTo("SDS");
        assertThat(d.rgUf()).isEqualTo("PE");
        assertThat(d.passaporteNumero()).isEqualTo("FX123456");
        assertThat(d.passaportePais()).isEqualTo("BR");
        assertThat(d.rnmNumero()).isEqualTo("V1234567");
        assertThat(d.resumo()).isEqualTo("rg ctps passaporte rnm");

        assertThatThrownBy(() -> DocumentosPessoais.validar(new DocumentosPessoais(null, "123456", null, "XX", null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null), HOJE))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(new DocumentosPessoais(null, "123456", null, null, HOJE.plusDays(1), null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null), HOJE))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void conselhoCnhTituloPisECartaoSus() {
        DocumentosPessoais d = DocumentosPessoais.validar(outros("120.5662.034-2", "123 4567 8901", "ab", "0123 4567 8901", "898 0011 2233 4455",
                List.of(new RegistroConselho("crmv", "12.345", "pe", null), new RegistroConselho("  ", " ", null, null))), HOJE);
        assertThat(d.pisNumero()).isEqualTo("12056620342");
        assertThat(d.cnhNumero()).isEqualTo("12345678901");
        assertThat(d.cnhCategoria()).isEqualTo("AB");
        assertThat(d.tituloEleitorNumero()).isEqualTo("012345678901");
        assertThat(d.cnsNumero()).isEqualTo("898001122334455");
        assertThat(d.conselhos()).containsExactly(new RegistroConselho("CRMV", "12345", "PE", null));
        assertThat(d.mascarado().conselhos().getFirst().numero()).isEqualTo("•••45");
        assertThat(d.resumo()).isEqualTo("cnh titulo pis cns conselhos:1");

        assertThatThrownBy(() -> DocumentosPessoais.validar(outros("120.5662.034-5", null, null, null, null, null), HOJE))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(outros(null, null, "Z", null, null, null), HOJE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(outros(null, null, null, null, "123", null), HOJE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(outros(null, null, null, null, null,
                List.of(new RegistroConselho(null, "123", null, null))), HOJE)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> DocumentosPessoais.validar(outros(null, null, null, null, null,
                List.of(new RegistroConselho("CRM", "1", null, null), new RegistroConselho("CRM", "2", null, null),
                        new RegistroConselho("CRM", "3", null, null), new RegistroConselho("CRM", "4", null, null),
                        new RegistroConselho("CRM", "5", null, null), new RegistroConselho("CRM", "6", null, null))), HOJE))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void tudoEmBrancoViraNadaEMascaraMostraSoOsDoisUltimos() {
        assertThat(DocumentosPessoais.validar(cpf("   "), HOJE)).isNull();
        assertThat(DocumentosPessoais.validar(vazio(), HOJE)).isNull();
        DocumentosPessoais m = DocumentosPessoais.validar(cpf(pontuado("11144477735")), HOJE).mascarado();
        assertThat(m.cpf()).isEqualTo("•••••••••35").doesNotContain("444");
    }

    @Test
    void cifraSoAbreNaMesmaContaENaoGuardaOTextoEmClaro() {
        String chave = java.util.Base64.getEncoder().encodeToString(new byte[32]);
        DocumentosCipher cipher = new DocumentosCipher(chave, (SecurityProperties) null);
        String conta = UUID.randomUUID().toString();
        String gravado = cipher.cifrar("{\"cpf\":\"11144477735\"}", conta);
        assertThat(gravado).startsWith("v1:").doesNotContain("11144477735");
        assertThat(cipher.decifrar(gravado, conta)).contains("11144477735");
        assertThatThrownBy(() -> cipher.decifrar(gravado, UUID.randomUUID().toString())).isInstanceOf(IllegalStateException.class);
        String adulterado = gravado.substring(0, gravado.length() - 4) + "AAAA";
        assertThatThrownBy(() -> cipher.decifrar(adulterado, conta)).isInstanceOf(IllegalStateException.class);
    }
}
