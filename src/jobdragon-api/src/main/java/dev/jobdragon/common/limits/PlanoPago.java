package dev.jobdragon.common.limits;

import java.util.UUID;

/**
 * Diz se a conta tem um plano pago ativo. O núcleo pergunta por aqui (por exemplo, a regra de inatividade nunca exclui
 * conta paga); quem responde é a versão hospedada (pasta comercial). Sem implementação (espelho público, uso local),
 * nenhuma conta tem plano pago.
 */
@FunctionalInterface
public interface PlanoPago {

    boolean temPlanoPago(UUID userId);

    PlanoPago NENHUM = userId -> false;
}
