#!/usr/bin/env bash
# Publica uma versão no servidor: compila no seu computador, envia, troca o painel de forma atômica e reinicia a API
# conferindo o health. Se o health falhar, volta para a versão anterior sozinho.
# Uso (no seu computador, na raiz do repositório): scripts/servidor/publicar.sh usuario@servidor [porta-ssh]
set -euo pipefail
alvo="$1"; porta="${2:-22}"
raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
versao="$(date -u +%Y%m%d%H%M%S)"
( cd "$raiz/src/jobdragon-api" && ./mvnw -q -B package -DskipTests )
( cd "$raiz/src/jobdragon-web" && npm ci --no-audit --no-fund && npm run build )
jar="$(ls "$raiz"/src/jobdragon-api/target/jobdragon-api-*.jar | head -1)"
ssh -p "$porta" "$alvo" "mkdir -p /tmp/jd-$versao"
scp -P "$porta" -q "$jar" "$alvo:/tmp/jd-$versao/app.jar"
scp -P "$porta" -q -r "$raiz/src/jobdragon-web/dist" "$alvo:/tmp/jd-$versao/painel"
ssh -p "$porta" -t "$alvo" "sudo bash -s" <<REMOTO
set -euo pipefail
install -o jobdragon -g jobdragon -m 640 /tmp/jd-$versao/app.jar /opt/jobdragon/app-$versao.jar
anterior="\$(readlink -f /opt/jobdragon/app.jar || true)"
ln -sfn /opt/jobdragon/app-$versao.jar /opt/jobdragon/app.jar
mkdir -p /var/www/jobdragon/releases && cp -r /tmp/jd-$versao/painel /var/www/jobdragon/releases/$versao
painel_anterior="\$(readlink -f /var/www/jobdragon/atual || true)"
ln -sfn /var/www/jobdragon/releases/$versao /var/www/jobdragon/atual.novo && mv -Tf /var/www/jobdragon/atual.novo /var/www/jobdragon/atual
systemctl restart jobdragon-api
for i in \$(seq 1 60); do curl -fsS http://127.0.0.1:8080/actuator/health | grep -q UP && break; sleep 2; done
if ! curl -fsS http://127.0.0.1:8080/actuator/health | grep -q UP; then
  echo "Health falhou: voltando para a versão anterior." >&2
  [[ -n "\$anterior" ]] && ln -sfn "\$anterior" /opt/jobdragon/app.jar
  [[ -n "\$painel_anterior" ]] && ln -sfn "\$painel_anterior" /var/www/jobdragon/atual
  systemctl restart jobdragon-api; exit 1
fi
ls -1dt /opt/jobdragon/app-*.jar | tail -n +4 | xargs -r rm -f
ls -1dt /var/www/jobdragon/releases/* | tail -n +4 | xargs -r rm -rf
rm -rf /tmp/jd-$versao
echo "Versão $versao no ar."
REMOTO
