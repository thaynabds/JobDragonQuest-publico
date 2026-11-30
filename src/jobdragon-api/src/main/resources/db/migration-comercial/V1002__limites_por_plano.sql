-- Limites por plano (#275): vagas distintas com currículo ou carta no mês. Rever a mesma vaga não conta de novo.
create table uso_curriculo_vaga (
    id        uuid primary key,
    user_id   uuid not null references app_user (id) on delete cascade,
    mes       varchar(7) not null,
    job_id    uuid not null,
    criado_em timestamp with time zone not null,
    constraint uk_uso_curriculo_vaga unique (user_id, mes, job_id)
);
