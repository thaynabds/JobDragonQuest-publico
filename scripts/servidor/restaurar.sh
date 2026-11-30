#!/usr/bin/env bash
# Restaura um backup do Job Dragon. Use num banco de teste primeiro (teste mensal) e só depois em produção.
# Uso: sudo scripts/servidor/restaurar.sh <arquivo.dump.age | nome no R2> <chave-privada-age> [banco]   (banco padrão: jobdragon_teste)
set -euo pipefail
origem="$1"; chave="$2"; banco="${3:-jobdragon_teste}"
[[ "$banco" =~ ^[a-z_][a-z0-9_]{0,40}$ ]] || { echo "nome de banco inválido" >&2; exit 2; }
[[ -f "$origem" || "$origem" =~ ^jobdragon-[0-9TZ]+\.dump\.age$ ]] || { echo "arquivo de backup inválido" >&2; exit 2; }
remoto="${JOBDRAGON_BACKUP_REMOTO:-r2:jobdragon-backups}"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
if [[ -f "$origem" ]]; then cp "$origem" "$tmp/b.age"; else rclone copyto "$remoto/$origem" "$tmp/b.age"; fi
age -d -i "$chave" -o "$tmp/b.dump" "$tmp/b.age"
if [[ "$banco" == "jobdragon" ]]; then
  read -r -p "Isto SUBSTITUI o banco de produção. Pare a API antes (systemctl stop jobdragon-api). Digite RESTAURAR: " ok
  [[ "$ok" == "RESTAURAR" ]] || { echo "cancelado"; exit 1; }
fi
sudo -u postgres psql -v ON_ERROR_STOP=1 -q -c "SELECT 1 FROM pg_database WHERE datname = '$banco'" | grep -q 1 \
  || sudo -u postgres createdb -O jobdragon "$banco"
sudo -u postgres pg_restore --clean --if-exists --no-owner --role=jobdragon -d "$banco" "$tmp/b.dump"
echo "Restaurado em $banco. Confira: sudo -u postgres psql -d $banco -c 'select count(*) from app_user'"
