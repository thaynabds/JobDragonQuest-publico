package dev.jobdragon.comercial;

import java.util.UUID;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import dev.jobdragon.privacy.ExportContributor;
import dev.jobdragon.privacy.ExportWriter;

/**
 * Dados comerciais da pessoa no "baixar todos os meus dados" (#265): plano e conversas com a equipe. Ficam de fora quem
 * da equipe deu a Cortesia ou escreveu cada resposta (só "da equipe: sim/não") e os alertas de segurança.
 */
@Component
@Order(10)
class ComercialExportContributor implements ExportContributor {

    @Override
    public void contribute(UUID u, ExportWriter out) {
        out.table("plano", "select plano, origem, provedor, inicio, fim, renovacao_cancelada_em, criada_em, atualizada_em from assinatura where user_id = ?", u);
        out.table("avisos_de_pagamento", "select ativo, dias_antes, intervalo_dias, no_dia, por_email, no_painel, atualizado_em "
                + "from lembrete_pagamento where user_id = ?", u);
        out.table("motivos_de_cancelamento", "select motivo, comentario, onde_emprego, detalhe_emprego, criado_em "
                + "from cancelamento_motivo where user_id = ? order by criado_em", u);
        out.table("aceite_dos_termos", "select versao, aceito_em from aceite_termos where user_id = ?", u);
        out.table("conversas_com_a_equipe", "select id, assunto, titulo, situacao, criado_em, atualizado_em from chamado where user_id = ?", u);
        out.table("conversas_mensagens", "select m.chamado_id, m.da_equipe, m.texto, m.criada_em from chamado_mensagem m "
                + "join chamado c on c.id = m.chamado_id where c.user_id = ? order by m.criada_em", u);
    }
}
