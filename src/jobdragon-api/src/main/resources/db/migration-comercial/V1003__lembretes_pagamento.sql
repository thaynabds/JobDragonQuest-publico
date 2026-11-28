-- Avisos de pagamento configuráveis (#297).

-- Quando a pessoa cancela a renovação: o plano segue até o fim e os avisos passam a dizer "vence" em vez de "renova".
alter table assinatura add column renovacao_cancelada_em timestamp with time zone;

-- Como cada pessoa quer ser avisada. Sem linha aqui, vale o padrão: 3 dias antes, todo dia, no dia, e-mail e painel.
create table lembrete_pagamento (
    user_id        uuid primary key references app_user (id) on delete cascade,
    ativo          boolean not null default true,
    dias_antes     integer not null default 3,
    intervalo_dias integer not null default 1,
    no_dia         boolean not null default true,
    por_email      boolean not null default true,
    no_painel      boolean not null default true,
    atualizado_em  timestamp with time zone not null,
    constraint ck_lembrete_dias_antes check (dias_antes between 0 and 30),
    constraint ck_lembrete_intervalo check (intervalo_dias between 1 and 30)
);

-- Um aviso por pessoa, vencimento e dia: rodar o agendador de novo (ou em duas instâncias) não repete o aviso.
create table lembrete_pagamento_envio (
    user_id    uuid not null references app_user (id) on delete cascade,
    vencimento date not null,
    dia        date not null,
    primary key (user_id, vencimento, dia)
);

-- Por que a pessoa cancelou (opcional). Se arrumou emprego, onde arrumou.
create table cancelamento_motivo (
    id              uuid primary key,
    user_id         uuid not null references app_user (id) on delete cascade,
    motivo          varchar(30) not null,
    comentario      varchar(1000),
    onde_emprego    varchar(30),
    detalhe_emprego varchar(1000),
    criado_em       timestamp with time zone not null
);
create index ix_cancelamento_motivo_criado on cancelamento_motivo (criado_em);
