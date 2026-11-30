-- E-mail transacional (#286): confirmação de e-mail e recuperação de senha por link.
alter table app_user add column email_verified_at timestamp with time zone;
-- Contas que já existiam continuam valendo como confirmadas (não pedem nada de quem já usa).
update app_user set email_verified_at = created_at;

-- Links de uso único: só o hash fica guardado; o link vale até expires_at.
create table email_token (
    id         uuid primary key,
    user_id    uuid not null references app_user (id) on delete cascade,
    kind       varchar(20) not null,
    email      varchar(254) not null,
    token_hash varchar(64) not null,
    expires_at timestamp with time zone not null,
    used_at    timestamp with time zone,
    created_at timestamp with time zone not null,
    constraint uk_email_token unique (token_hash)
);
create index ix_email_token_user on email_token (user_id, kind);
