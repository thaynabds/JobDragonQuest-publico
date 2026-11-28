-- Verificação em duas etapas (#285): TOTP (app autenticador) com códigos de reserva e desafio de login.
-- O segredo fica cifrado (AES-GCM) com uma chave que não está no banco: um vazamento do banco não entrega o 2FA.
alter table app_user add column totp_secret varchar(200);
alter table app_user add column totp_enabled_at timestamp with time zone;
-- Último passo de 30 s aceito: o mesmo código não serve duas vezes (repetição).
alter table app_user add column totp_last_step bigint;

create table two_factor_backup_code (
    id         uuid primary key,
    user_id    uuid not null references app_user (id) on delete cascade,
    code_hash  varchar(64) not null,
    used_at    timestamp with time zone,
    created_at timestamp with time zone not null,
    constraint uk_two_factor_backup_code unique (code_hash)
);
create index ix_two_factor_backup_user on two_factor_backup_code (user_id);

-- Segunda etapa do login: vale 5 minutos, uma vez, e queima depois de 5 códigos errados.
create table login_challenge (
    id          uuid primary key,
    user_id     uuid not null references app_user (id) on delete cascade,
    token_hash  varchar(64) not null,
    attempts    integer not null,
    remember_me boolean not null,
    expires_at  timestamp with time zone not null,
    used_at     timestamp with time zone,
    created_at  timestamp with time zone not null,
    constraint uk_login_challenge unique (token_hash)
);
