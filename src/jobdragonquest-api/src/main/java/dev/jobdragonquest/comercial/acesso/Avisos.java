package dev.jobdragonquest.comercial.acesso;

import java.util.UUID;

import org.springframework.stereotype.Component;

import dev.jobdragonquest.notifications.NotificationDraft;
import dev.jobdragonquest.notifications.NotificationPriority;
import dev.jobdragonquest.notifications.NotificationService;
import dev.jobdragonquest.notifications.NotificationType;

/** Avisos no sino do painel para a equipe e para as pessoas, usando o serviço de avisos do núcleo. */
@Component
public class Avisos {

    private final NotificationService notifications;
    private final Equipe equipe;

    public Avisos(NotificationService notifications, Equipe equipe) {
        this.notifications = notifications;
        this.equipe = equipe;
    }

    /** O painel mostra "título: detalhe" para avisos de ação; sem detalhe, cairia na frase genérica de candidatura. */
    public void para(UUID userId, String chave, String titulo, String mensagem) {
        NotificationDraft draft = new NotificationDraft(NotificationType.ACTION_REQUIRED.name(), NotificationType.ACTION_REQUIRED,
                NotificationPriority.HIGH, chave, null, null, null, null, titulo, mensagem, titulo + ": " + mensagem, null, null, null);
        notifications.record(userId, draft);
    }

    public void paraEquipe(String chave, String titulo, String mensagem) {
        equipe.membros().forEach(membro -> para(membro.getId(), chave + ":" + membro.getId(), titulo, mensagem));
    }
}
