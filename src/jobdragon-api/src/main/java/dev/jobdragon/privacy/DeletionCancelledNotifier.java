package dev.jobdragon.privacy;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import dev.jobdragon.identity.AuthService.AccountDeletionCancelled;
import dev.jobdragon.notifications.NotificationDraft;
import dev.jobdragon.notifications.NotificationPriority;
import dev.jobdragon.notifications.NotificationService;
import dev.jobdragon.notifications.NotificationType;

/** Avisa no sino que a exclusão da conta foi cancelada porque a pessoa entrou de novo dentro do prazo (#265). */
@Component
class DeletionCancelledNotifier {

    private final NotificationService notifications;

    DeletionCancelledNotifier(NotificationService notifications) {
        this.notifications = notifications;
    }

    @EventListener
    void on(AccountDeletionCancelled event) {
        String titulo = "Exclusão da conta cancelada";
        String detalhe = "Você entrou de novo dentro do prazo, então nada foi apagado. Para apagar, peça de novo em Configurações.";
        notifications.record(event.userId(), new NotificationDraft(NotificationType.ACTION_REQUIRED.name(), NotificationType.ACTION_REQUIRED,
                NotificationPriority.HIGH, "privacidade:exclusao-cancelada:" + System.currentTimeMillis(), null, null, null, null, titulo, detalhe,
                titulo + ": " + detalhe, null, null, null));
    }
}
