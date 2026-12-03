package dev.jobdragon.privacy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.common.limits.PlanoPago;
import dev.jobdragon.email.EmailService;
import dev.jobdragon.identity.AuthService;
import dev.jobdragon.identity.UserAccount;
import dev.jobdragon.identity.UserAccountRepository;

/** Aplica a regra de inatividade: avisa por e-mail nos dias combinados e exclui a conta no dia 90 (sem assinatura paga). */
@Service
class InatividadeService {

    private static final Logger log = LoggerFactory.getLogger(InatividadeService.class);

    private final UserAccountRepository users;
    private final ObjectProvider<PlanoPago> planoPago;
    private final AuthService auth;
    private final EmailService email;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    InatividadeService(UserAccountRepository users, ObjectProvider<PlanoPago> planoPago, AuthService auth, EmailService email, JdbcTemplate jdbc, Clock clock) {
        this.users = users;
        this.planoPago = planoPago;
        this.auth = auth;
        this.email = email;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    /** Uma passada: devolve quantas contas tiveram alguma ação (aviso ou exclusão). */
    @Transactional
    public int executar() {
        Instant agora = clock.instant();
        LocalDate hoje = LocalDate.ofInstant(agora, ZoneOffset.UTC);
        // Só entra quem já passou dos primeiros 20 dias sem entrar: o restante não tem ação possível.
        List<UserAccount> candidatas = users.findByDeletionRequestedAtIsNullAndLastLoginAtBefore(agora.minus(Duration.ofDays(20)));
        int acoes = 0;
        for (UserAccount conta : candidatas) {
            try {
                acoes += aplicar(conta, agora, hoje) ? 1 : 0;
            } catch (RuntimeException ex) {
                // Uma conta com erro não pode travar as outras; o erro não traz e-mail nem dado pessoal.
                log.warn("Falha na regra de inatividade para uma conta: {}", ex.getClass().getSimpleName());
            }
        }
        return acoes;
    }

    private boolean aplicar(UserAccount conta, Instant agora, LocalDate hoje) {
        UUID id = conta.getId();
        long dias = Duration.between(conta.getLastLoginAt(), agora).toDays();
        boolean paga = planoPago.getIfAvailable(() -> PlanoPago.NENHUM).temPlanoPago(id);
        switch (RegraInatividade.acaoPara(dias, paga)) {
            case EXCLUIR -> {
                auth.excluirPorInatividade(id, agora);
                return true;
            }
            case AVISAR -> {
                Integer enviados = jdbc.queryForObject("select count(*) from aviso_inatividade where user_id = ? and data_aviso = ?", Integer.class, id, hoje);
                if (enviados != null && enviados > 0) {
                    return false;
                }
                long restantes = RegraInatividade.DIAS_PARA_EXCLUIR - dias;
                if (email.ativo()) {
                    email.enviarPronto(MensagemInatividade.montar(conta.getEmail(), conta.getDisplayName(), conta.getLocale(), restantes,
                            conta.getLastLoginAt(), email.urlBase() + "/entrar"));
                }
                jdbc.update("insert into aviso_inatividade (user_id, data_aviso, dias_sem_entrar) values (?, ?, ?)", id, hoje, (int) dias);
                return true;
            }
            default -> {
                return false;
            }
        }
    }
}
