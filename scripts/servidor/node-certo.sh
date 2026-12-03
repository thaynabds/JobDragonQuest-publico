#!/usr/bin/env bash
# Garante o Node que o painel pede (22 ou mais) antes de compilar. Usado pelo publicar.sh com "source".
# Node antigo no PATH e nvm instalado: troca para o Node 22 do nvm só nesta execução. Sem como resolver, para com aviso.

NODE_MINIMO=22

node_major() {
  local v
  v="$(node -v 2>/dev/null)" || return 1
  v="${v#v}"
  printf '%s\n' "${v%%.*}"
}

garantir_node() {
  local atual
  atual="$(node_major || echo 0)"
  if (( atual >= NODE_MINIMO )); then
    return 0
  fi
  local nvm_sh="${NVM_DIR:-$HOME/.nvm}/nvm.sh"
  if [[ -s "$nvm_sh" ]]; then
    # shellcheck disable=SC1090
    . "$nvm_sh"
    nvm use "$NODE_MINIMO" >/dev/null 2>&1 || true
    atual="$(node_major || echo 0)"
  fi
  if (( atual < NODE_MINIMO )); then
    echo "O painel precisa do Node $NODE_MINIMO ou mais (achei o ${atual}). Instale com: nvm install $NODE_MINIMO" >&2
    return 1
  fi
  echo "Usando o Node $(node -v) para compilar o painel."
}
