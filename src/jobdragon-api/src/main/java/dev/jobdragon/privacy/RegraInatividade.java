package dev.jobdragon.privacy;

import java.util.Set;

/**
 * Regra de inatividade: conta sem assinatura paga e sem entrar por 90 dias é excluída. Avisos por e-mail em 20, 30, 40,
 * 50, 60, 70, 75 e 80 dias, e todos os dias de 80 até a exclusão. Conta com assinatura paga nunca entra na regra.
 */
final class RegraInatividade {

    static final int DIAS_PARA_EXCLUIR = 90;
    static final int INICIO_AVISOS_DIARIOS = 80;
    static final Set<Integer> DIAS_DE_AVISO = Set.of(20, 30, 40, 50, 60, 70, 75, 80);

    enum Acao { NADA, AVISAR, EXCLUIR }

    private RegraInatividade() {
    }

    static Acao acaoPara(long diasSemEntrar, boolean temAssinaturaPaga) {
        if (temAssinaturaPaga || diasSemEntrar < 0) {
            return Acao.NADA;
        }
        if (diasSemEntrar >= DIAS_PARA_EXCLUIR) {
            return Acao.EXCLUIR;
        }
        if (diasSemEntrar >= INICIO_AVISOS_DIARIOS || DIAS_DE_AVISO.contains((int) diasSemEntrar)) {
            return Acao.AVISAR;
        }
        return Acao.NADA;
    }
}
