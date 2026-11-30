package dev.jobdragon.identity;

import dev.jobdragon.common.error.DomainException;

/**
 * Nome da pessoa vindo do cadastro ou das Configurações (#303). Com nome e sobrenome, os dois são obrigatórios e o
 * nome completo vira "nome sobrenome"; sem eles (clientes antigos), vale o nome completo.
 */
record Nome(String primeiro, String ultimo, String completo) {

    boolean separado() {
        return primeiro != null;
    }

    static Nome de(String primeiro, String ultimo, String completo) {
        String p = limpo(primeiro);
        String u = limpo(ultimo);
        if (!p.isEmpty() || !u.isEmpty()) {
            if (p.isEmpty() || u.isEmpty()) {
                throw DomainException.badRequest("name_required", "Preencha nome e sobrenome");
            }
            return new Nome(p, u, p + " " + u);
        }
        String c = limpo(completo);
        if (c.isEmpty()) {
            throw DomainException.badRequest("name_required", "Preencha nome e sobrenome");
        }
        return new Nome(null, null, c);
    }

    /** Tira espaços sobrando e caracteres de controle (quebra de linha no nome viraria cabeçalho ou linha falsa em e-mail). */
    private static String limpo(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replaceAll("\\p{Cntrl}", " ").strip().replaceAll("\\s+", " ");
    }
}
