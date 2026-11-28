-- Meus dados (#265): exclusão com 7 dias para desistir, cota de arquivos por conta e auditoria encadeada por hash.
alter table app_user add column deletion_requested_at timestamp with time zone;
-- Cota própria da conta (em bytes); vazio usa a cota padrão do servidor (jobdragonquest.storage.quota).
alter table app_user add column storage_quota_bytes bigint;

-- Cada registro novo guarda a posição na cadeia, o hash do anterior e o próprio hash. Registros antigos ficam sem.
alter table audit_log add column seq bigint;
alter table audit_log add column prev_hash varchar(64);
alter table audit_log add column hash varchar(64);
create unique index uk_audit_log_seq on audit_log (seq);

-- Cabeça da cadeia: uma linha só, travada a cada registro para a ordem nunca se embaralhar.
create table audit_chain_head (
    id        integer primary key,
    last_seq  bigint not null,
    last_hash varchar(64) not null
);
insert into audit_chain_head (id, last_seq, last_hash)
values (1, 0, '0000000000000000000000000000000000000000000000000000000000000000');
