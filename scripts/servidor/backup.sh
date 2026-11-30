#!/usr/bin/env bash
# Backup diário do banco do Job Dragon: pg_dump comprimido, cifrado com age (só a sua chave privada abre),
# 7 dias no disco e cópia no Cloudflare R2 (plano gratuito: 10 GB) apagada depois de 30 dias.
# Instalar: sudo install -m 750 backup.sh /usr/local/sbin/jobdragon-backup
#           sudo crontab -e  ->  15 3 * * * /usr/local/sbin/jobdragon-backup >> /var/log/jobdragon-backup.log 2>&1
# Pré-requisitos (uma vez): apt install age rclone; chave pública do age em /etc/jobdragon/backup.age.pub;
#   rclone config com um remoto "r2" (Cloudflare R2, chave só com acesso ao bucket); bucket "jobdragon-backups".
# Opcional: JOBDRAGON_BACKUP_PING=https://hc-ping.com/<uuid> (Healthchecks.io gratuito avisa se o backup não rodar).
set -euo pipefail
umask 077
destino=/var/backups/jobdragon
remoto="${JOBDRAGON_BACKUP_REMOTO:-r2:jobdragon-backups}"
chave_publica=/etc/jobdragon/backup.age.pub
mkdir -p "$destino"
arquivo="$destino/jobdragon-$(date -u +%Y%m%dT%H%M%SZ).dump.age"

# Formato custom (-Fc): comprimido e restaurável tabela a tabela. Roda como o usuário postgres (sem senha na linha).
sudo -u postgres pg_dump -Fc --no-owner jobdragon | age -R "$chave_publica" -o "$arquivo"
[[ -s "$arquivo" ]] || { echo "backup vazio" >&2; exit 1; }

rclone copy --no-traverse "$arquivo" "$remoto/"
find "$destino" -name 'jobdragon-*.dump.age' -mtime +7 -delete
rclone delete --min-age 30d "$remoto/" || true

echo "$(date -u +%FT%TZ) backup ok: $(basename "$arquivo") ($(du -h "$arquivo" | cut -f1))"
[[ -n "${JOBDRAGON_BACKUP_PING:-}" ]] && curl -fsS --max-time 10 -o /dev/null "$JOBDRAGON_BACKUP_PING" || true
