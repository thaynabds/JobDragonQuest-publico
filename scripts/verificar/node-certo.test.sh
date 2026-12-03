#!/usr/bin/env bash
# Testa scripts/servidor/node-certo.sh com node e nvm falsos, sem tocar no sistema. Termina com NODE_CERTO_OK.
set -euo pipefail

repo="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
falhar() { echo "FALHOU: $1" >&2; exit 1; }

# Cria um "node" falso que responde a versão pedida.
node_falso() { mkdir -p "$1"; printf '#!/usr/bin/env bash\necho v%s\n' "$2" >"$1/node"; chmod +x "$1/node"; }
node_falso "$work/antigo" 20.20.2
node_falso "$work/novo" 22.23.3
mkdir -p "$work/nvm"
# nvm falso: "nvm use 22" põe o Node 22 falso na frente do PATH.
cat >"$work/nvm/nvm.sh" <<EOF
nvm() { [[ "\$1" == use && "\$2" == 22 ]] && PATH="$work/novo:\$PATH"; }
EOF

roda() { # roda garantir_node num shell limpo com o PATH e o NVM_DIR dados
  env -i HOME="$work" PATH="$1:/usr/bin:/bin" NVM_DIR="$2" bash -c ". '$repo/scripts/servidor/node-certo.sh'; garantir_node && node -v"
}

saida="$(roda "$work/novo" "$work/sem-nvm")" || falhar "Node 22 já no PATH deveria passar"
[[ "$saida" == *v22.23.3 ]] || falhar "deveria usar o Node 22 do PATH: $saida"

saida="$(roda "$work/antigo" "$work/nvm")" || falhar "Node 20 com nvm deveria trocar para o 22"
[[ "$saida" == *v22.23.3 ]] || falhar "deveria trocar para o Node 22 do nvm: $saida"

if roda "$work/antigo" "$work/sem-nvm" 2>"$work/erro"; then falhar "Node 20 sem nvm deveria parar"; fi
grep -q "precisa do Node 22" "$work/erro" || falhar "faltou a mensagem clara"

echo NODE_CERTO_OK
