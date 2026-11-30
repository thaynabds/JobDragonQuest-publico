#!/usr/bin/env bash
# Comando do dia a dia do Job Dragon no servidor. Instalado em /usr/local/bin/jobdragon.
#   jobdragon status      situação da API, do site e do banco
#   jobdragon logs        acompanha os logs da API ao vivo (Ctrl+C sai)
#   jobdragon reiniciar   reinicia a API e espera ela responder
#   jobdragon config      edita /etc/jobdragon/api.env e reinicia a API
#   jobdragon versao      mostra a versão no ar e as anteriores guardadas
#   jobdragon backup      faz um backup agora
set -euo pipefail

saude() { curl -fsS --max-time 5 http://127.0.0.1:8080/actuator/health 2>/dev/null | grep -q UP; }
esperar() { for _ in $(seq 1 60); do saude && { echo "API respondendo."; return 0; }; sleep 2; done; echo "A API não respondeu em 2 minutos. Veja: jobdragon logs" >&2; return 1; }

case "${1:-status}" in
  status)
    printf 'API (jobdragon-api): %s\n' "$(systemctl is-active jobdragon-api)"
    printf 'Saúde da API:        %s\n' "$(saude && echo OK || echo 'sem resposta')"
    printf 'Nginx:               %s\n' "$(systemctl is-active nginx)"
    printf 'PostgreSQL:          %s\n' "$(systemctl is-active postgresql)"
    printf 'Versão no ar:        %s\n' "$(basename "$(readlink -f /opt/jobdragon/app.jar 2>/dev/null)" 2>/dev/null || echo nenhuma)"
    falta="$(sudo grep -E '^JOBDRAGON_[A-Z0-9_]+=$' /etc/jobdragon/api.env 2>/dev/null | cut -d= -f1 | tr '\n' ' ')"
    [[ -n "$falta" ]] && printf 'Config sem valor:    %s\n' "$falta"
    ;;
  logs) sudo journalctl -u jobdragon-api -f -n 100 ;;
  reiniciar) sudo systemctl restart jobdragon-api && esperar ;;
  config) sudo "${EDITOR:-nano}" /etc/jobdragon/api.env && sudo systemctl restart jobdragon-api && esperar ;;
  versao)
    echo "No ar: $(readlink -f /opt/jobdragon/app.jar 2>/dev/null || echo nenhuma)"
    echo "Guardadas:"; ls -1t /opt/jobdragon/app-*.jar 2>/dev/null || echo "  nenhuma"
    ;;
  backup) sudo /usr/local/sbin/jobdragon-backup ;;
  *) sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
