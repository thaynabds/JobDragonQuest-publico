-- Estado da conta (#263): suspensa ou banida fica em modo restrito (ver a própria conta, apagar e falar com a equipe).
-- O motivo é mostrado para a própria pessoa. Papéis novos (SUPPORT e OWNER) cabem no varchar(20) que já existe.
alter table app_user add column status varchar(20) not null default 'ACTIVE';
alter table app_user add column suspended_until timestamp with time zone;
alter table app_user add column suspension_reason varchar(300);
