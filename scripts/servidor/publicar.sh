#!/usr/bin/env bash
# Publica uma versão no servidor: compila no seu computador, envia, troca o painel de forma atômica e reinicia a API
# conferindo o health. Se o health falhar, volta para a versão anterior sozinho.
# Uso (no seu computador, na raiz do repositório): scripts/servidor/publicar.sh [usuario@]servidor [porta-ssh]
# Exemplo: scripts/servidor/publicar.sh jobdragon.works 8060   (o sudo do servidor pede a sua senha uma vez)
set -euo pipefail
alvo="$1"; porta="${2:-22}"
raiz="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
versao="$(date -u +%Y%m%d%H%M%S)"
( cd "$raiz/src/jobdragon-api" && ./mvnw -q -B package -DskipTests )
# shellcheck source=node-certo.sh
. "$raiz/scripts/servidor/node-certo.sh"
garantir_node
( cd "$raiz/src/jobdragon-web" && npm ci --no-audit --no-fund && npm run build )
jar="$(ls "$raiz"/src/jobdragon-api/target/jobdragon-api-*.jar | grep -v -- '-plain' | head -1)"

# Pasta de envio na sua home do servidor (700), não no /tmp que outros usuários enxergam.
envio=".jobdragon-envio/$versao"
local_tmp="$(mktemp -d)"; trap 'rm -rf "$local_tmp"' EXIT
cat > "$local_tmp/trocar.sh" <<'REMOTO'
set -euo pipefail
envio="$1"; versao="$2"
install -o jobdragon -g jobdragon -m 640 "$envio/app.jar" /opt/jobdragon/app-$versao.jar
anterior="$(readlink -f /opt/jobdragon/app.jar || true)"
ln -sfn /opt/jobdragon/app-$versao.jar /opt/jobdragon/app.jar
mkdir -p /var/www/jobdragon/releases
cp -r "$envio/painel" /var/www/jobdragon/releases/$versao
chown -R root:root /var/www/jobdragon/releases/$versao
chmod -R a+rX,go-w /var/www/jobdragon/releases/$versao
painel_anterior="$(readlink -f /var/www/jobdragon/atual || true)"
ln -sfn /var/www/jobdragon/releases/$versao /var/www/jobdragon/atual.novo && mv -Tf /var/www/jobdragon/atual.novo /var/www/jobdragon/atual
systemctl restart jobdragon-api
for i in $(seq 1 60); do curl -fsS http://127.0.0.1:8080/actuator/health 2>/dev/null | grep -q UP && break; sleep 2; done
if ! curl -fsS http://127.0.0.1:8080/actuator/health 2>/dev/null | grep -q UP; then
  echo "Health falhou: voltando para a versão anterior. Veja: jobdragon logs" >&2
  [[ -n "$anterior" && -f "$anterior" ]] && ln -sfn "$anterior" /opt/jobdragon/app.jar
  [[ -n "$painel_anterior" && -d "$painel_anterior" ]] && ln -sfn "$painel_anterior" /var/www/jobdragon/atual
  systemctl restart jobdragon-api; rm -rf "$envio"; exit 1
fi
ls -1dt /opt/jobdragon/app-*.jar | tail -n +4 | xargs -r rm -f
ls -1dt /var/www/jobdragon/releases/* | tail -n +4 | xargs -r rm -rf
rm -rf "$envio"
echo "Versão $versao no ar."
REMOTO

ssh -p "$porta" "$alvo" "mkdir -p -m 700 .jobdragon-envio && mkdir -m 700 '$envio'"
scp -P "$porta" -q "$jar" "$alvo:$envio/app.jar"
scp -P "$porta" -q -r "$raiz/src/jobdragon-web/dist" "$alvo:$envio/painel"
scp -P "$porta" -q "$local_tmp/trocar.sh" "$alvo:$envio/trocar.sh"
# -t dá um terminal ao sudo para ele pedir a senha.
ssh -t -p "$porta" "$alvo" "sudo bash \"\$HOME/$envio/trocar.sh\" \"\$HOME/$envio\" '$versao'"
