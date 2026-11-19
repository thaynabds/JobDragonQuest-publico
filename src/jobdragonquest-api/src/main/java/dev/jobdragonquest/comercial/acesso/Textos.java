package dev.jobdragonquest.comercial.acesso;

import dev.jobdragonquest.common.error.DomainException;

/** Limpeza de texto que vem da tela: sem caracteres de controle (menos quebra de linha e tab), sem espaços nas pontas. */
public final class Textos {

    private Textos() {
    }

    public static String limpo(String valor, int maximo, String campo, boolean obrigatorio) {
        String texto = valor == null ? "" : valor.replaceAll("[\\p{Cntrl}&&[^\\n\\t]]", "").strip();
        if (obrigatorio && texto.isEmpty()) {
            throw DomainException.badRequest("invalid_" + campo, "Preencha o campo " + campo);
        }
        if (texto.length() > maximo) {
            throw DomainException.badRequest("invalid_" + campo, "O campo " + campo + " tem até " + maximo + " caracteres");
        }
        return texto.isEmpty() ? null : texto;
    }
}
