-- Pagamentos (Mercado Pago no Brasil, Paddle no exterior) e aceite dos Termos. Nenhum dado de cartão passa por aqui:
-- quem cobra são as provedoras; guardamos só o identificador da assinatura nelas para renovar ou cancelar.

alter table assinatura add column provedor varchar(20);
alter table assinatura add column assinatura_externa varchar(120);

-- Cada aviso das provedoras é processado uma vez só (elas reenviam o mesmo aviso até receber 200).
create table pagamento_evento (
    id          uuid primary key,
    provedor    varchar(20) not null,
    evento_id   varchar(150) not null,
    tipo        varchar(80) not null,
    user_id     uuid references app_user (id) on delete set null,
    recebido_em timestamp with time zone not null,
    constraint uk_pagamento_evento unique (provedor, evento_id)
);

-- Versão dos Termos e da Política que a pessoa aceitou, e quando. Sem IP nem navegador (dado mínimo, LGPD art. 6º, III).
create table aceite_termos (
    id        uuid primary key,
    user_id   uuid not null references app_user (id) on delete cascade,
    versao    varchar(20) not null,
    aceito_em timestamp with time zone not null,
    constraint uk_aceite_termos unique (user_id, versao)
);
