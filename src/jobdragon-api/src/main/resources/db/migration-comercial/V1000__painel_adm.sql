-- Painel de ADM, fase 1 (#263). Fica em db/migration-comercial, fora do espelho público (#258). Números a partir de
-- V1000 para nunca disputar a numeração com as migrações do núcleo.

-- Plano de cada conta. Nesta fase só existe a Cortesia, dada pela equipe; teste e assinatura paga entram depois.
create table assinatura (
    id            uuid primary key,
    user_id       uuid not null references app_user (id) on delete cascade,
    plano         varchar(20) not null,
    origem        varchar(20) not null,
    inicio        timestamp with time zone not null,
    fim           timestamp with time zone,
    motivo        varchar(300),
    concedida_por uuid references app_user (id) on delete set null,
    criada_em     timestamp with time zone not null,
    atualizada_em timestamp with time zone not null,
    constraint uk_assinatura_user unique (user_id)
);

-- Central de mensagens com a equipe.
create table chamado (
    id            uuid primary key,
    user_id       uuid not null references app_user (id) on delete cascade,
    assunto       varchar(20) not null,
    titulo        varchar(120) not null,
    situacao      varchar(20) not null,
    criado_em     timestamp with time zone not null,
    atualizado_em timestamp with time zone not null
);
create index ix_chamado_user on chamado (user_id, atualizado_em);
create index ix_chamado_situacao on chamado (situacao, atualizado_em);

create table chamado_mensagem (
    id         uuid primary key,
    chamado_id uuid not null references chamado (id) on delete cascade,
    autor_id   uuid references app_user (id) on delete set null,
    da_equipe  boolean not null,
    texto      varchar(5000) not null,
    criada_em  timestamp with time zone not null
);
create index ix_chamado_mensagem on chamado_mensagem (chamado_id, criada_em);

-- Alertas de atividade suspeita para a equipe. A chave evita repetir o mesmo alerta.
create table alerta (
    id            uuid primary key,
    chave         varchar(160) not null,
    tipo          varchar(40) not null,
    nivel         varchar(20) not null,
    user_id       uuid references app_user (id) on delete cascade,
    detalhe       varchar(300) not null,
    criado_em     timestamp with time zone not null,
    resolvido_em  timestamp with time zone,
    resolvido_por uuid references app_user (id) on delete set null,
    constraint uk_alerta_chave unique (chave)
);
create index ix_alerta_aberto on alerta (resolvido_em, criado_em);
