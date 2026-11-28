package dev.jobdragon.email;

/** Quem entrega a mensagem. Em produção, SMTP; nos testes, uma caixa de saída em memória. */
public interface EmailSender {

    void enviar(Email email);
}
