#!/usr/bin/env bash
# Atualiza as faixas de IP do Cloudflare no Nginx (IP real do visitante) e no firewall (só o Cloudflare chega na 80/443).
# Uso: sudo scripts/servidor/cloudflare-ips.sh   (rodar na instalação e uma vez por mês pelo cron)
set -euo pipefail
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
curl -fsS --max-time 20 https://www.cloudflare.com/ips-v4 -o "$tmp/v4"
curl -fsS --max-time 20 https://www.cloudflare.com/ips-v6 -o "$tmp/v6"
# Lista vazia ou com lixo não pode apagar o firewall: confere o formato antes de usar.
grep -Eq '^[0-9.]+/[0-9]+$' "$tmp/v4" && grep -Eq '^[0-9a-f:]+/[0-9]+$' "$tmp/v6" || { echo "lista do Cloudflare inválida" >&2; exit 1; }
[[ $(wc -l < "$tmp/v4") -ge 10 ]] || { echo "lista IPv4 curta demais" >&2; exit 1; }

{
  echo "# Gerado por cloudflare-ips.sh em $(date -u +%FT%TZ). Não edite à mão."
  while read -r ip; do [[ -n "$ip" ]] && echo "set_real_ip_from $ip;"; done < <(cat "$tmp/v4" "$tmp/v6")
  echo "real_ip_header CF-Connecting-IP;"
} > /etc/nginx/conf.d/cloudflare-ip-real.conf
nginx -t && systemctl reload nginx

# Firewall: apaga as regras antigas de 80/443 e libera só as faixas do Cloudflare.
while ufw status numbered | grep -q '# cloudflare'; do
  n="$(ufw status numbered | grep '# cloudflare' | head -1 | sed -E 's/^\[ *([0-9]+)\].*/\1/')"
  yes | ufw delete "$n" >/dev/null
done
while read -r ip; do
  [[ -z "$ip" ]] && continue
  ufw allow proto tcp from "$ip" to any port 80,443 comment cloudflare >/dev/null
done < <(cat "$tmp/v4" "$tmp/v6")
echo "Faixas do Cloudflare aplicadas no Nginx e no ufw."
