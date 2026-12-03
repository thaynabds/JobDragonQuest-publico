#!/usr/bin/env bash
# Dá aos documentos pessoais uma chave de cifra própria (JOBDRAGON_DOCUMENTOS_KEY) em vez da derivada do segredo do JWT.
# Só aplica se nenhum documento estiver salvo: os que já existem foram cifrados com a chave antiga e deixariam de abrir.
# A API fica parada durante a conferência e a troca, para ninguém salvar no meio. A chave é gerada aqui e nunca aparece.
# Uso no servidor: sudo bash chave-documentos.sh
set -euo pipefail
[[ $EUID -eq 0 ]] || { echo "Rode com sudo." >&2; exit 1; }
env_file=/etc/jobdragon/api.env
[[ -f "$env_file" ]] || { echo "Não achei $env_file." >&2; exit 1; }

if grep -q '^JOBDRAGON_DOCUMENTOS_KEY=.' "$env_file"; then
  echo "A chave dos documentos já existe. Nada mudou."
  exit 0
fi

religar() { systemctl start jobdragon-api; }
systemctl stop jobdragon-api
trap religar EXIT

salvos="$(sudo -u postgres psql -d jobdragon -tAc "SELECT count(*) FROM account_setting WHERE setting_key = 'documentos_pessoais'")"
if [[ ! "$salvos" =~ ^[0-9]+$ ]]; then
  echo "Não consegui contar os documentos salvos. Nada mudou." >&2
  exit 1
fi
if (( salvos > 0 )); then
  echo "Já há $salvos conta(s) com documentos salvos: trocar a chave faria eles deixarem de abrir. Nada mudou." >&2
  exit 1
fi

# Grava sem a chave passar pela linha de comando (não aparece no ps) e mantém dono e permissão do arquivo.
tmp="$(mktemp)"
chmod 600 "$tmp"
grep -v '^JOBDRAGON_DOCUMENTOS_KEY=' "$env_file" > "$tmp" || true
printf 'JOBDRAGON_DOCUMENTOS_KEY=%s\n' "$(openssl rand -base64 32)" >> "$tmp"
cat "$tmp" > "$env_file"
rm -f "$tmp"
chown root:jobdragon "$env_file"; chmod 640 "$env_file"

trap - EXIT
religar
no_ar() {
  for _ in $(seq 1 60); do
    curl -fsS http://127.0.0.1:8080/actuator/health 2>/dev/null | grep -q UP && return 0
    sleep 2
  done
  return 1
}
if no_ar; then
  echo "Chave própria dos documentos ativa e API no ar."
  exit 0
fi
# Sem health, volta ao que era: tira a chave nova e religa.
tmp="$(mktemp)"
chmod 600 "$tmp"
grep -v '^JOBDRAGON_DOCUMENTOS_KEY=' "$env_file" > "$tmp" || true
cat "$tmp" > "$env_file"; rm -f "$tmp"
chown root:jobdragon "$env_file"; chmod 640 "$env_file"
systemctl restart jobdragon-api
echo "A API não respondeu com a chave nova; voltei como estava. Veja: journalctl -u jobdragon-api -n 50" >&2
exit 1
