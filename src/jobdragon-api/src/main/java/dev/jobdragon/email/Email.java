package dev.jobdragon.email;

/** Uma mensagem pronta para sair: texto puro e HTML com o mesmo conteúdo. */
public record Email(String para, String assunto, String texto, String html) {

    public Email {
        // Quebra de linha no assunto viraria cabeçalho novo (injeção de cabeçalho de e-mail).
        assunto = assunto == null ? "" : assunto.replaceAll("[\\r\\n]+", " ").strip();
    }
}
