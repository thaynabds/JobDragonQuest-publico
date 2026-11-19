#!/usr/bin/env bash
# Teste de verdade do criar-acesso-total.sh (#263): sobe um PostgreSQL descartável, aplica o esquema do núcleo, cria
# duas contas e confere que só a conta pedida vira Acesso Total, com registro na auditoria; que e-mail inexistente e
# tentativa de injeção não alteram nada. Não toca em nenhum banco de verdade.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
bin="$(dirname "$(ls /usr/lib/postgresql/*/bin/initdb 2>/dev/null | sort -V | tail -1)")"
[[ -x "$bin/initdb" ]] || { echo "PostgreSQL (initdb) não encontrado" >&2; exit 1; }
work="$(mktemp -d)"
port=$((20000 + RANDOM % 20000))
cleanup() { "$bin/pg_ctl" -D "$work/pg" stop -m immediate >/dev/null 2>&1 || true; rm -rf "$work"; }
trap cleanup EXIT

"$bin/initdb" -D "$work/pg" -U teste --auth=trust >/dev/null
"$bin/pg_ctl" -D "$work/pg" -o "-p $port -c listen_addresses=127.0.0.1 -c unix_socket_directories=''" -l "$work/pg.log" -w start >/dev/null
export PGHOST=127.0.0.1 PGPORT=$port PGUSER=teste
"$bin/createdb" jdq
psql -X -q -v ON_ERROR_STOP=1 -d jdq -f "$root/src/jobdragonquest-api/src/main/resources/db/migration/V1__schema_inicial.sql" >/dev/null
psql -X -q -v ON_ERROR_STOP=1 -d jdq <<'SQL'
insert into app_user (id, email, password_hash, display_name, role, locale, time_zone, created_at, updated_at) values
 (gen_random_uuid(), 'dona@example.com', 'x', 'Dona', 'USER', 'pt-BR', 'America/Sao_Paulo', now(), now()),
 (gen_random_uuid(), 'outra@example.com', 'x', 'Outra', 'USER', 'pt-BR', 'America/Sao_Paulo', now(), now());
SQL

cat > "$work/env" <<ENV
JOBDRAGONQUEST_DB_URL=jdbc:postgresql://127.0.0.1:$port/jdq
JOBDRAGONQUEST_DB_USER=teste
JOBDRAGONQUEST_DB_PASSWORD=
ENV
run() { JOBDRAGONQUEST_ENV_FILE="$work/env" bash "$root/scripts/comercial/criar-acesso-total.sh" "$@"; }
q() { psql -X -q -t -A -d jdq -c "$1"; }
fail() { echo "FALHOU: $1" >&2; exit 1; }

out="$(run '  Dona@Example.com ' --sim)" || fail "promoção da conta existente"
[[ "$out" == *ACESSO_TOTAL_OK* ]] || fail "marcador de sucesso"
[[ "$(q "select role from app_user where email='dona@example.com'")" == "OWNER" ]] || fail "dona virou OWNER"
[[ "$(q "select role from app_user where email='outra@example.com'")" == "USER" ]] || fail "outra continuou USER"
[[ "$(q "select count(*) from audit_log where action='admin.acesso_total_pelo_servidor'")" == "1" ]] || fail "auditoria registrada"

if run 'ninguem@example.com' --sim >/dev/null 2>&1; then fail "e-mail inexistente deveria falhar"; fi
if run "x' or '1'='1" --sim >/dev/null 2>&1; then fail "injeção deveria falhar"; fi
[[ "$(q "select count(*) from app_user where role='OWNER'")" == "1" ]] || fail "injeção não promoveu ninguém"
if echo nao | run 'outra@example.com' >/dev/null 2>&1; then fail "sem confirmação não pode alterar"; fi
[[ "$(q "select role from app_user where email='outra@example.com'")" == "USER" ]] || fail "sem SIM nada muda"
echo "ACESSO_TOTAL_TESTADO_OK"
