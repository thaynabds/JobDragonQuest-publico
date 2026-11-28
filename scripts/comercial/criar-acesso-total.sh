#!/usr/bin/env bash
# Dá o papel de Acesso Total (OWNER) a uma conta que JÁ EXISTE (#263). Roda só no servidor, por quem tem acesso SSH:
# nenhuma rota da API permite virar ADM sozinho. O e-mail é passado ao psql como variável (:'email'), nunca colado no
# SQL. A senha do banco vem do .env (permissão 600) e não aparece na tela nem nos argumentos do processo.
#
# Uso: scripts/comercial/criar-acesso-total.sh <email-da-conta> [--sim]
#   1. Crie a conta normalmente pelo site, com a sua senha.
#   2. Rode este script no servidor com o e-mail dessa conta.
#   3. Entre de novo no painel: o menu Administração aparece.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
email="${1:-}"
confirm="${2:-}"
if [[ -z "$email" || "$email" == -* ]]; then
  echo "Uso: $0 <email-da-conta> [--sim]" >&2
  exit 2
fi
email="$(printf '%s' "$email" | tr '[:upper:]' '[:lower:]' | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"

env_file="${JOBDRAGON_ENV_FILE:-$root/.env}"
# Lê só as variáveis do banco, sem executar o arquivo: o api.env do servidor é formato systemd e pode ter valores
# que o bash não aceita como script (ex.: "Job Dragon <nao-responda@...>").
if [[ -f "$env_file" ]]; then
  while IFS= read -r linha; do
    [[ "$linha" =~ ^(JOBDRAGON_DB_URL|JOBDRAGON_DB_USER|JOBDRAGON_DB_PASSWORD)=(.*)$ ]] || continue
    printf -v "${BASH_REMATCH[1]}" '%s' "${BASH_REMATCH[2]}"
  done < "$env_file"
fi
url="${JOBDRAGON_DB_URL:?Defina JOBDRAGON_DB_URL no .env}"
if [[ ! "$url" =~ ^jdbc:postgresql://([^:/]+):?([0-9]*)/([A-Za-z0-9_]+)$ ]]; then
  echo "JOBDRAGON_DB_URL fora do formato jdbc:postgresql://host:porta/banco" >&2
  exit 2
fi
export PGHOST="${BASH_REMATCH[1]}" PGPORT="${BASH_REMATCH[2]:-5432}" PGDATABASE="${BASH_REMATCH[3]}"
export PGUSER="${JOBDRAGON_DB_USER:?Defina JOBDRAGON_DB_USER no .env}"
export PGPASSWORD="${JOBDRAGON_DB_PASSWORD:-}"

if [[ "$confirm" != "--sim" ]]; then
  read -r -p "Dar Acesso Total à conta $email? Digite SIM para confirmar: " answer
  [[ "$answer" == "SIM" ]] || { echo "Nada foi alterado."; exit 1; }
fi

result="$(psql -X -q -t -A -v ON_ERROR_STOP=1 -v email="$email" <<'SQL'
begin;
with promovida as (
  update app_user set role = 'OWNER', updated_at = now() where email = :'email' returning id
), registro as (
  insert into audit_log (id, user_id, action, entity_type, entity_id, details, created_at)
  select gen_random_uuid(), id, 'admin.acesso_total_pelo_servidor', 'user', id, 'Acesso Total dado pelo script do servidor', now()
  from promovida
  returning id
)
select count(*) from promovida;
commit;
SQL
)"
if [[ "$(printf '%s' "$result" | tr -d '[:space:]')" != "1" ]]; then
  echo "Nenhuma conta com o e-mail $email. Crie a conta pelo site primeiro." >&2
  exit 1
fi
echo "Acesso Total dado a $email. Saia e entre de novo no painel."
echo "ACESSO_TOTAL_OK"
