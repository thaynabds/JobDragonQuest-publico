package dev.jobdragon.privacy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import dev.jobdragon.privacy.RegraInatividade.Acao;

class RegraInatividadeTest {

    @Test
    void nao_faz_nada_nos_primeiros_dias_e_nos_dias_sem_aviso() {
        assertEquals(Acao.NADA, RegraInatividade.acaoPara(0, false));
        assertEquals(Acao.NADA, RegraInatividade.acaoPara(19, false));
        assertEquals(Acao.NADA, RegraInatividade.acaoPara(25, false));
        assertEquals(Acao.NADA, RegraInatividade.acaoPara(79 - 10, false));
    }

    @Test
    void avisa_nos_dias_combinados_20_30_40_50_60_70_75_e_80() {
        for (int dia : new int[] {20, 30, 40, 50, 60, 70, 75, 80}) {
            assertEquals(Acao.AVISAR, RegraInatividade.acaoPara(dia, false), "dia " + dia);
        }
    }

    @Test
    void avisa_todos_os_dias_do_80_ao_89() {
        for (int dia = 80; dia < 90; dia++) {
            assertEquals(Acao.AVISAR, RegraInatividade.acaoPara(dia, false), "dia " + dia);
        }
    }

    @Test
    void exclui_no_dia_90_e_depois() {
        assertEquals(Acao.EXCLUIR, RegraInatividade.acaoPara(90, false));
        assertEquals(Acao.EXCLUIR, RegraInatividade.acaoPara(400, false));
    }

    @Test
    void conta_com_assinatura_paga_nunca_entra_na_regra() {
        for (long dia : new long[] {20, 30, 75, 80, 89, 90, 500}) {
            assertEquals(Acao.NADA, RegraInatividade.acaoPara(dia, true), "dia " + dia);
        }
    }

    @Test
    void dias_negativos_por_relogio_defasado_nao_fazem_nada() {
        assertEquals(Acao.NADA, RegraInatividade.acaoPara(-1, false));
    }
}
