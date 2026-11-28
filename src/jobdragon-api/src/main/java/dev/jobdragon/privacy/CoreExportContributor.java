package dev.jobdragon.privacy;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Dados do núcleo no ZIP (#265). Cada consulta filtra pela conta (direto ou pela tabela-mãe). Ficam de fora, de
 * propósito: hash da senha, sessões (refresh tokens), códigos de recuperação e o hash dos tokens pessoais.
 */
@Component
@Order(0)
class CoreExportContributor implements ExportContributor {

    private final JdbcTemplate jdbc;

    CoreExportContributor(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void contribute(UUID u, ExportWriter out) {
        out.table("conta", "select id, email, display_name, first_name, last_name, role, locale, time_zone, status, suspension_reason, suspended_until, "
                + "storage_quota_bytes, created_at, updated_at from app_user where id = ?", u);
        out.table("configuracoes", "select * from account_setting where user_id = ?", u);
        out.table("avisos_configuracao", "select * from notification_settings where user_id = ?", u);
        out.table("avisos_preferencias", "select * from notification_preference where user_id = ?", u);
        out.table("avisos", "select * from notification where user_id = ?", u);
        out.table("tokens_pessoais", "select id, name, prefix, created_at, expires_at, last_used_at, revoked_at from personal_token where user_id = ?", u);
        out.table("perfis", "select * from profile where user_id = ?", u);
        for (String child : new String[] {"profile_title", "profile_location", "profile_work_mode", "profile_skill", "profile_language",
                "profile_entry", "profile_work_country", "profile_employment_type", "profile_excluded_company", "profile_include_keyword",
                "profile_exclude_keyword", "profile_industry", "profile_answer"}) {
            out.table("perfis_" + child.substring("profile_".length()),
                    "select c.* from " + child + " c join profile p on p.id = c.profile_id where p.user_id = ?", u);
        }
        out.table("vagas", "select * from job where user_id = ?", u);
        out.table("vagas_requisitos", "select c.* from job_requirement c join job j on j.id = c.job_id where j.user_id = ?", u);
        out.table("vagas_idiomas", "select c.* from job_language c join job j on j.id = c.job_id where j.user_id = ?", u);
        out.table("candidaturas", "select * from job_application where user_id = ?", u);
        out.table("candidaturas_historico", "select c.* from application_event c join job_application a on a.id = c.application_id where a.user_id = ?", u);
        out.table("candidaturas_contatos", "select c.* from application_contact c join job_application a on a.id = c.application_id where a.user_id = ?", u);
        out.table("fontes_vigiadas", "select * from watched_source where user_id = ?", u);
        out.table("fontes_perfis", "select c.* from watched_source_profile c join watched_source s on s.id = c.source_id where s.user_id = ?", u);
        out.table("fontes_palavras", "select c.* from watched_source_keyword c join watched_source s on s.id = c.source_id where s.user_id = ?", u);
        out.table("fontes_coletas", "select c.* from source_run c join watched_source s on s.id = c.source_id where s.user_id = ?", u);
        out.table("concursos", "select * from contest where user_id = ?", u);
        out.table("concursos_paginas", "select c.* from contest_watch c join contest k on k.id = c.contest_id where k.user_id = ?", u);
        out.table("concursos_documentos", "select c.* from contest_document c join contest k on k.id = c.contest_id where k.user_id = ?", u);
        out.table("concursos_mencoes", "select c.* from contest_match c join contest k on k.id = c.contest_id where k.user_id = ?", u);
        out.table("envio_automatico", "select * from envio_automatico where user_id = ?", u);
        // Sem a coluna data: o "select *" trazia todos os arquivos para a memória só para descartá-los na limpeza.
        out.table("documentos", "select id, profile_id, application_id, kind, name, content_type, size_bytes, sha256, version, extracted_text, "
                + "created_at from stored_document where user_id = ?", u);
        out.table("historico_de_atividade", "select action, entity_type, entity_id, details, created_at from audit_log where user_id = ? order by created_at", u);
        // Um arquivo por consulta: o driver do PostgreSQL leria todas as linhas de uma vez, com todos os arquivos juntos.
        List<Map<String, Object>> docs = jdbc.queryForList("select id, name from stored_document where user_id = ? order by created_at", u);
        for (Map<String, Object> doc : docs) {
            String name = String.valueOf(doc.get("id")).substring(0, 8) + "-" + doc.get("name");
            jdbc.query("select data from stored_document where id = ? and user_id = ?", rs -> {
                out.file(name, rs.getBinaryStream("data"));
            }, doc.get("id"), u);
        }
    }
}
