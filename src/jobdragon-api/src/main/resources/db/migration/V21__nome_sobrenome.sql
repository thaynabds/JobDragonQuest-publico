-- Nome e sobrenome separados (#303). display_name continua como o nome completo (busca, telas, currículo).
-- Contas antigas ficam com os dois vazios e o primeiro nome cai na primeira palavra do nome completo.
alter table app_user add column first_name varchar(60);
alter table app_user add column last_name varchar(59);
