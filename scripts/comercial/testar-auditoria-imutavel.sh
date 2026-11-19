#!/usr/bin/env bash
# Teste de verdade da auditoria só de inclusão (#265): sobe um PostgreSQL descartável e a API (que aplica todas as
# migrações, inclusive o gatilho de db/vendor/postgresql), cria contas, apaga uma pelo fluxo real (pedido + prazo
# vencido) e confere que UPDATE, DELETE e TRUNCATE na auditoria são recusados e que a cadeia de hash continua íntegra.
# Não toca em nenhum banco nem API de verdade.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
api="$root/src/jobdragonquest-api"
bin="$(dirname "$(ls /usr/lib/postgresql/*/bin/initdb 2>/dev/null | sort -V | tail -1)")"
[[ -x "$bin/initdb" ]] || { echo "PostgreSQL (initdb) não encontrado" >&2; exit 1; }
jar="$(ls "$api"/target/jobdragonquest-api-*.jar 2>/dev/null | grep -v plain | head -1 || true)"
if [[ -z "$jar" ]]; then
  (cd "$api" && ./mvnw -q -B -ntp -o -DskipTests -Dcheckstyle.skip -Djacoco.skip=true package)
  jar="$(ls "$api"/target/jobdragonquest-api-*.jar | grep -v plain | head -1)"
fi
work="$(mktemp -d)"
pgport=$((20000 + RANDOM % 20000))
apiport=$((40000 + RANDOM % 10000))
api_pid=""
cleanup() {
  [[ -n "$api_pid" ]] && kill "$api_pid" 2>/dev/null || true
  "$bin/pg_ctl" -D "$work/pg" stop -m immediate >/dev/null 2>&1 || true
  rm -rf "$work"
}
trap cleanup EXIT
fail() { echo "FALHOU: $1" >&2; tail -20 "$work/api.log" >&2 2>/dev/null || true; exit 1; }

"$bin/initdb" -D "$work/pg" -U jdq --auth=trust >/dev/null
"$bin/pg_ctl" -D "$work/pg" -o "-p $pgport -c listen_addresses=127.0.0.1 -c unix_socket_directories=''" -l "$work/pg.log" -w start >/dev/null
export PGHOST=127.0.0.1 PGPORT=$pgport PGUSER=jdq
"$bin/createdb" jdq
q() { psql -X -q -t -A -d jdq -c "$1"; }

JOBDRAGONQUEST_DB_URL="jdbc:postgresql://127.0.0.1:$pgport/jdq" JOBDRAGONQUEST_DB_USER=jdq JOBDRAGONQUEST_DB_PASSWORD=x \
  JOBDRAGONQUEST_PORT=$apiport JOBDRAGONQUEST_SECURE_COOKIES=false JOBDRAGONQUEST_JWT_SECRET="$(openssl rand -base64 48)" \
  JOBDRAGONQUEST_SOURCES_SCHEDULER_ENABLED=false java -jar "$jar" >"$work/api.log" 2>&1 &
api_pid=$!
for _ in $(seq 1 90); do curl -fs "http://127.0.0.1:$apiport/actuator/health" >/dev/null 2>&1 && break; sleep 2; done
curl -fs "http://127.0.0.1:$apiport/actuator/health" >/dev/null || fail "API não subiu"

base="http://127.0.0.1:$apiport"
senha="$(openssl rand -hex 16)"
post() { curl -fs -X POST "$base$1" -H 'Content-Type: application/json' -H "Origin: http://127.0.0.1:5173" ${3:+-H "Authorization: Bearer $3"} -d "$2"; }
token() { node -e "let s='';process.stdin.on('data',d=>s+=d).on('end',()=>console.log(JSON.parse(s).accessToken))"; }
dona="$(post /api/v1/auth/register "{\"email\":\"dona@example.com\",\"password\":\"$senha\",\"displayName\":\"Dona\"}" | token)"
outra="$(post /api/v1/auth/register "{\"email\":\"outra@example.com\",\"password\":\"$senha\",\"displayName\":\"Outra\"}" | token)"
[[ -n "$dona" && -n "$outra" ]] || fail "cadastro"

# Apagar a conta pelo fluxo real: pede, o prazo vence, e o login depois do prazo apaga de vez.
curl -fs -o /dev/null -X POST "$base/api/v1/me/delete" -H 'Content-Type: application/json' -H "Authorization: Bearer $outra" \
  -d "{\"currentPassword\":\"$senha\"}" || fail "pedido de exclusão"
q "update app_user set deletion_requested_at = now() - interval '8 days' where email = 'outra@example.com'" >/dev/null
post /api/v1/auth/login "{\"email\":\"outra@example.com\",\"password\":\"$senha\"}" >/dev/null 2>&1 && fail "login depois do prazo deveria falhar"
[[ "$(q "select count(*) from app_user where email = 'outra@example.com'")" == "0" ]] || fail "conta apagada de vez"
[[ "$(q "select count(*) from audit_log where action = 'privacy.account_purged'")" == "1" ]] || fail "exclusão registrada na auditoria"

# A auditoria recusa qualquer mudança, mesmo para o dono das tabelas.
for sql in "update audit_log set details = 'x'" "delete from audit_log" "truncate audit_log" "delete from audit_chain_head"; do
  if q "$sql" >/dev/null 2>&1; then fail "deveria recusar: $sql"; fi
done

# A cadeia continua íntegra: o Acesso Total confere pela API.
q "update app_user set role = 'OWNER' where email = 'dona@example.com'" >/dev/null
dona="$(post /api/v1/auth/login "{\"email\":\"dona@example.com\",\"password\":\"$senha\"}" | token)"
resultado="$(curl -fs "$base/api/v1/admin/auditoria/verificar" -H "Authorization: Bearer $dona")" || fail "verificação da cadeia"
echo "$resultado" | node -e "let s='';process.stdin.on('data',d=>s+=d).on('end',()=>{const r=JSON.parse(s);if(!r.ok||r.checked<5||r.checked!==r.headSeq){console.error(s);process.exit(1)}})" \
  || fail "cadeia íntegra"
echo "AUDITORIA_IMUTAVEL_OK"
