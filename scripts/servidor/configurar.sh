#!/usr/bin/env bash
# Assistente para preencher /etc/jobdragon/api.env sem abrir editor: dados da vendedora (aparecem nos Termos e na
# Privacidade) e chaves de pagamento (digitadas sem aparecer na tela). Enter em branco mantém o valor atual.
# Uso no servidor: sudo bash configurar.sh   (ou: sudo jobdragon-configurar)
set -euo pipefail
[[ $EUID -eq 0 ]] || { echo "Rode com sudo." >&2; exit 1; }
env_file=/etc/jobdragon/api.env
[[ -f "$env_file" ]] || { echo "Não achei $env_file. Rode o instalar.sh primeiro." >&2; exit 1; }

atual() { grep -E "^$1=" "$env_file" | head -1 | cut -d= -f2- || true; }

gravar() {
  local chave="$1" valor="$2" tmp
  tmp="$(mktemp "${env_file}.XXXXXX")"
  grep -v -E "^$chave=" "$env_file" > "$tmp" || true
  printf '%s=%s\n' "$chave" "$valor" >> "$tmp"
  chown root:jobdragon "$tmp"; chmod 640 "$tmp"
  mv -f "$tmp" "$env_file"
}

valido() {
  # Sem quebra de linha nem caractere de controle (viraria outra variável no arquivo) e com tamanho razoável.
  [[ "$1" != *$'\n'* && "$1" != *$'\r'* && ! "$1" =~ [[:cntrl:]] && ${#1} -le 2000 ]]
}

perguntar() {
  local chave="$1" texto="$2" secreto="${3:-}" valor agora
  agora="$(atual "$chave")"
  if [[ -n "$secreto" ]]; then
    [[ -n "$agora" ]] && texto="$texto [já preenchido; Enter mantém]" || texto="$texto [vazio]"
    read -rs -p "$texto: " valor; echo
  else
    read -r -p "$texto [${agora:-vazio}]: " valor
  fi
  [[ -z "$valor" ]] && return 0
  valido "$valor" || { echo "  Valor recusado (tem quebra de linha, caractere de controle ou é longo demais)."; return 0; }
  gravar "$chave" "$valor"
  echo "  ok"
}

echo "== Dados da vendedora (aparecem nas páginas de Termos e Privacidade)"
perguntar JOBDRAGON_LEGAL_NOME "Nome completo ou razão social"
perguntar JOBDRAGON_LEGAL_DOCUMENTO "CPF ou CNPJ"
perguntar JOBDRAGON_LEGAL_EMAIL "E-mail de contato para clientes"
perguntar JOBDRAGON_LEGAL_CIDADE "Cidade e estado (ex.: Recife/PE)"

echo
echo "== Pagamentos (Enter em branco pula; nada aparece enquanto você cola)"
perguntar JOBDRAGON_MP_ACCESS_TOKEN "Mercado Pago: Access Token de produção (APP_USR-...)" secreto
perguntar JOBDRAGON_MP_WEBHOOK_SECRET "Mercado Pago: assinatura secreta do webhook" secreto
perguntar JOBDRAGON_PADDLE_API_KEY "Paddle: API key (pdl_live_...)" secreto
perguntar JOBDRAGON_PADDLE_CLIENT_TOKEN "Paddle: client-side token (live_...)" secreto
perguntar JOBDRAGON_PADDLE_WEBHOOK_SECRET "Paddle: secret key da notificação (pdl_ntfset_...)" secreto

echo
echo "Reiniciando a API..."
systemctl restart jobdragon-api
for _ in $(seq 1 60); do
  curl -fsS --max-time 5 http://127.0.0.1:8080/actuator/health 2>/dev/null | grep -q UP && { echo "API no ar com a configuração nova."; echo "CONFIG_OK"; exit 0; }
  sleep 2
done
echo "A API não respondeu em 2 minutos. Veja: jobdragon logs" >&2
exit 1
