-- Auditoria só aceita inclusão (#265). Vale só no PostgreSQL (pasta db/vendor/postgresql); os testes em H2 conferem a
-- cadeia de hash, e este gatilho é conferido por scripts/comercial/testar-auditoria-imutavel.sh.
create or replace function jdq_audit_log_imutavel() returns trigger language plpgsql as $$
begin
    raise exception 'audit_log aceita só inclusão';
end;
$$;

create trigger tr_audit_log_imutavel before update or delete on audit_log
    for each row execute function jdq_audit_log_imutavel();

create trigger tr_audit_log_sem_truncate before truncate on audit_log
    for each statement execute function jdq_audit_log_imutavel();

create trigger tr_audit_chain_head_sem_delete before delete or truncate on audit_chain_head
    for each statement execute function jdq_audit_log_imutavel();
