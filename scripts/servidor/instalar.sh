#!/usr/bin/env bash
# Instala (ou atualiza) o Job Dragon num servidor Ubuntu que também serve para outros projetos.
# Pode rodar quantas vezes quiser: o que já existe fica como está (senhas, banco, configurações).
#
# Uso (no servidor, dentro da pasta enviada pelo seu computador):
#   sudo bash instalar.sh
#
# O que fica onde (o mesmo mapa vai para /srv/LEIA-ME.md):
#   /srv/jobdragon/        atalhos para tudo do Job Dragon (app, config, site, certificado)
#   /opt/jobdragon/        a API (app.jar e versões anteriores)
#   /etc/jobdragon/        configuração e segredos (api.env, só root e o serviço leem)
#   /var/www/jobdragon/    o painel (atual -> releases/<versão>)
#   /etc/ssl/cloudflare/   certificado de origem do Cloudflare
#   jobdragon status|logs|reiniciar|config|versao   comando para o dia a dia
set -euo pipefail

[[ $EUID -eq 0 ]] || { echo "Rode com sudo: sudo bash $0" >&2; exit 1; }
aqui="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DOMINIO="jobdragon.works"
export DEBIAN_FRONTEND=noninteractive

passo() { printf '\n== %s\n' "$*"; }

passo "Pacotes"
apt-get update -qq
apt-get install -y -qq nginx postgresql openjdk-21-jre-headless ufw fail2ban unattended-upgrades \
  age rclone curl openssl tesseract-ocr tesseract-ocr-por >/dev/null
systemctl enable --now unattended-upgrades >/dev/null 2>&1 || true

passo "Firewall (SSH aberto; 80/443 só para o Cloudflare)"
# Lê a saída inteira (sem sair cedo do awk) para o sshd não levar SIGPIPE e derrubar o script.
porta_ssh="$(sshd -T 2>/dev/null | awk '$1=="port" && !achou {print $2; achou=1}')" || true
[[ -n "$porta_ssh" ]] || porta_ssh="$(awk 'tolower($1)=="port"{p=$2} END{print p}' /etc/ssh/sshd_config /etc/ssh/sshd_config.d/*.conf 2>/dev/null)"
porta_ssh="${porta_ssh:-22}"
# Trava: só liga o firewall se o SSH estiver mesmo escutando nessa porta (senão você ficaria trancada para fora).
if ! ss -Htln "sport = :$porta_ssh" | grep -q .; then
  echo "O SSH não está escutando na porta $porta_ssh. Firewall NÃO ligado; confira e rode de novo." >&2; exit 1
fi
ufw allow "$porta_ssh/tcp" comment ssh >/dev/null
ufw default deny incoming >/dev/null
ufw default allow outgoing >/dev/null
ufw --force enable >/dev/null
echo "SSH liberado na porta $porta_ssh."

passo "fail2ban no SSH"
install -d /etc/fail2ban/jail.d
cat > /etc/fail2ban/jail.d/ssh.local <<EOF
# Bloqueia por 1 hora quem errar o login no SSH 5 vezes em 10 minutos.
[sshd]
enabled = true
port = $porta_ssh
maxretry = 5
findtime = 10m
bantime = 1h
EOF
systemctl enable --now fail2ban >/dev/null 2>&1
systemctl restart fail2ban

passo "Usuário e pastas do Job Dragon"
id jobdragon >/dev/null 2>&1 || useradd --system --home /opt/jobdragon --shell /usr/sbin/nologin jobdragon
install -d -o jobdragon -g jobdragon -m 750 /opt/jobdragon
install -d -o root -g jobdragon -m 750 /etc/jobdragon
install -d -m 755 /var/www/jobdragon /var/www/jobdragon/releases
install -d -m 755 /etc/ssl/cloudflare

passo "PostgreSQL (só local)"
pg_conf="$(ls /etc/postgresql/*/main/postgresql.conf | sort -V | tail -1)"
if ! grep -q "^listen_addresses = 'localhost'" "$pg_conf"; then
  sed -i "s/^#\?listen_addresses.*/listen_addresses = 'localhost'/" "$pg_conf"
  systemctl restart postgresql
fi
systemctl enable --now postgresql >/dev/null

env_file=/etc/jobdragon/api.env
[[ -f "$env_file" ]] || install -m 640 -o root -g jobdragon /dev/null "$env_file"
chown root:jobdragon "$env_file"; chmod 640 "$env_file"

# Define uma variável só se ela ainda não tiver valor. Valor nunca aparece na tela.
definir() {
  local chave="$1" valor="$2"
  if grep -q "^$chave=." "$env_file"; then return 0; fi
  local tmp; tmp="$(mktemp)"
  grep -v "^$chave=" "$env_file" > "$tmp" || true
  printf '%s=%s\n' "$chave" "$valor" >> "$tmp"
  cat "$tmp" > "$env_file"; rm -f "$tmp"
}
segredo() { openssl rand -base64 48 | tr -dc 'A-Za-z0-9' | cut -c1-"${1:-48}"; }

if [[ "$(sudo -u postgres psql -tAc "SELECT 1 FROM pg_roles WHERE rolname='jobdragon'")" != 1 ]]; then
  senha_db="$(segredo 32)"
  # A senha vai pelo stdin (printf é embutido no bash), nunca na linha de comando que outros usuários veem no ps.
  printf "CREATE ROLE jobdragon LOGIN PASSWORD '%s';\n" "$senha_db" | sudo -u postgres psql -q -v ON_ERROR_STOP=1
  # A senha nova só vale se o api.env não tinha outra; se tinha, alinha o banco com ela.
  if grep -q '^JOBDRAGON_DB_PASSWORD=.' "$env_file"; then
    senha_db="$(grep '^JOBDRAGON_DB_PASSWORD=' "$env_file" | cut -d= -f2-)"
    printf "ALTER ROLE jobdragon PASSWORD '%s';\n" "$senha_db" | sudo -u postgres psql -q -v ON_ERROR_STOP=1
  fi
  definir JOBDRAGON_DB_PASSWORD "$senha_db"
  unset senha_db
fi
[[ "$(sudo -u postgres psql -tAc "SELECT 1 FROM pg_database WHERE datname='jobdragon'")" == 1 ]] \
  || sudo -u postgres createdb -O jobdragon jobdragon
echo "Banco jobdragon pronto (papel jobdragon, só localhost)."

passo "Configuração (/etc/jobdragon/api.env)"
# Valores que vieram do seu computador (SMTP, preços do Paddle...). Só entram as chaves JOBDRAGON_*.
if [[ -f "$aqui/api.env" ]]; then
  while IFS= read -r linha; do
    [[ "$linha" =~ ^(JOBDRAGON_[A-Z0-9_]+)=(.+)$ ]] || continue
    definir "${BASH_REMATCH[1]}" "${BASH_REMATCH[2]}"
  done < "$aqui/api.env"
fi
definir JOBDRAGON_DB_URL "jdbc:postgresql://127.0.0.1:5432/jobdragon"
definir JOBDRAGON_DB_USER jobdragon
definir JOBDRAGON_JWT_SECRET "$(segredo 64)"
definir JOBDRAGON_TOTP_KEY "$(openssl rand -base64 32)"
# Chave própria dos documentos pessoais, só se nenhum documento foi salvo ainda: os já salvos usam a chave derivada
# do JWT e deixariam de abrir. Num servidor antigo com documentos, a derivada continua valendo.
salvos=erro
case "$(sudo -u postgres psql -d jobdragon -tAc "SELECT to_regclass('public.account_setting') IS NULL" 2>/dev/null)" in
  t) salvos=0 ;;
  f) salvos="$(sudo -u postgres psql -d jobdragon -tAc \
       "SELECT count(*) FROM account_setting WHERE setting_key = 'documentos_pessoais'" 2>/dev/null || echo erro)" ;;
esac
[[ "$salvos" == 0 ]] && definir JOBDRAGON_DOCUMENTOS_KEY "$(openssl rand -base64 32)"
definir JOBDRAGON_ALLOWED_ORIGINS "https://$DOMINIO"
definir JOBDRAGON_SECURE_COOKIES true
definir JOBDRAGON_ADDRESS 127.0.0.1
definir JOBDRAGON_PORT 8080
definir JOBDRAGON_FORWARD_HEADERS native
definir JOBDRAGON_CADASTROS_POR_IP_HORA 5
definir JOBDRAGON_URL_PUBLICA "https://$DOMINIO"
definir JOBDRAGON_PADDLE_AMBIENTE production
definir JOBDRAGON_TERMOS_VERSAO 2026-11-26
# Chaves que você ainda vai preencher ficam listadas vazias, para saber o que falta.
for chave in JOBDRAGON_MP_ACCESS_TOKEN JOBDRAGON_MP_WEBHOOK_SECRET JOBDRAGON_PADDLE_API_KEY \
  JOBDRAGON_PADDLE_CLIENT_TOKEN JOBDRAGON_PADDLE_WEBHOOK_SECRET JOBDRAGON_LEGAL_NOME \
  JOBDRAGON_LEGAL_DOCUMENTO JOBDRAGON_LEGAL_EMAIL JOBDRAGON_LEGAL_CIDADE JOBDRAGON_ALLOWED_EMAILS; do
  grep -q "^$chave=" "$env_file" || echo "$chave=" >> "$env_file"
done
echo "Faltam preencher: $(grep -E '^JOBDRAGON_[A-Z0-9_]+=$' "$env_file" | cut -d= -f1 | tr '\n' ' ')"

passo "Serviço da API (systemd)"
install -m 644 "$aqui/jobdragon-api.service" /etc/systemd/system/jobdragon-api.service
systemctl daemon-reload
systemctl enable jobdragon-api >/dev/null 2>&1

passo "Certificado de origem do Cloudflare"
curl -fsS --max-time 20 -o /etc/ssl/cloudflare/origin-pull-ca.pem \
  https://developers.cloudflare.com/ssl/static/authenticated_origin_pull_ca.pem
if [[ -f "$aqui/$DOMINIO.key" ]]; then
  install -m 600 -o root -g root "$aqui/$DOMINIO.key" /etc/ssl/cloudflare/$DOMINIO.key
  shred -u "$aqui/$DOMINIO.key" 2>/dev/null || rm -f "$aqui/$DOMINIO.key"
fi
[[ -f "$aqui/$DOMINIO.pem" ]] && install -m 644 "$aqui/$DOMINIO.pem" /etc/ssl/cloudflare/$DOMINIO.pem
tem_cert=no
[[ -s /etc/ssl/cloudflare/$DOMINIO.pem && -s /etc/ssl/cloudflare/$DOMINIO.key ]] && tem_cert=yes

passo "Nginx"
install -m 644 "$aqui/nginx-cabecalhos.conf" /etc/nginx/snippets/jobdragon-cabecalhos.conf
install -m 644 "$aqui/nginx-padrao.conf" /etc/nginx/sites-available/00-padrao
ln -sfn /etc/nginx/sites-available/00-padrao /etc/nginx/sites-enabled/00-padrao
rm -f /etc/nginx/sites-enabled/default
install -m 644 "$aqui/nginx-jobdragon.conf" /etc/nginx/sites-available/jobdragon
if [[ $tem_cert == yes ]]; then
  ln -sfn /etc/nginx/sites-available/jobdragon /etc/nginx/sites-enabled/jobdragon
else
  rm -f /etc/nginx/sites-enabled/jobdragon
  echo "Sem certificado ainda: o site do Job Dragon fica desligado até ele chegar."
fi
install -m 750 "$aqui/cloudflare-ips.sh" /usr/local/sbin/cloudflare-ips
/usr/local/sbin/cloudflare-ips
echo '0 4 1 * * root /usr/local/sbin/cloudflare-ips >> /var/log/cloudflare-ips.log 2>&1' > /etc/cron.d/cloudflare-ips
rm -f /etc/cron.d/jobdragon-cloudflare-ips
nginx -t 2>&1 | tail -1
systemctl enable --now nginx >/dev/null 2>&1
systemctl reload nginx

passo "Scripts de backup e comando do dia a dia"
install -m 750 "$aqui/backup.sh" /usr/local/sbin/jobdragon-backup
install -m 750 "$aqui/restaurar.sh" /usr/local/sbin/jobdragon-restaurar
install -m 755 "$aqui/jobdragon.sh" /usr/local/bin/jobdragon
install -m 750 "$aqui/configurar.sh" /usr/local/sbin/jobdragon-configurar

passo "Mapa do servidor (/srv)"
install -d -m 755 /srv/jobdragon
ln -sfn /opt/jobdragon        /srv/jobdragon/app
ln -sfn /etc/jobdragon        /srv/jobdragon/config
ln -sfn /var/www/jobdragon    /srv/jobdragon/site
ln -sfn /etc/ssl/cloudflare   /srv/jobdragon/certificado
ln -sfn /etc/nginx/sites-available/jobdragon /srv/jobdragon/nginx.conf
install -m 644 "$aqui/LEIA-ME-servidor.md" /srv/LEIA-ME.md

passo "Pronto"
echo "Certificado: $tem_cert   |   Próximo passo: publicar a primeira versão (scripts/servidor/publicar.sh)."
echo "Leia o mapa: cat /srv/LEIA-ME.md   |   Situação: jobdragon status"
