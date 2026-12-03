# Mapa do servidor

Este servidor roda vários projetos. Cada projeto tem uma pasta em `/srv/<projeto>/` com atalhos
para tudo o que é dele. Ao criar um projeto novo, siga o mesmo padrão e acrescente uma linha aqui.

## Projetos

| Projeto | Atalhos | Domínio | Porta interna |
|---|---|---|---|
| Job Dragon | `/srv/jobdragon/` | jobdragon.works | 8080 (só local) |

Portas internas ocupadas (não reutilize): **8080** Job Dragon, **5432** PostgreSQL (só local).

## Job Dragon

| Atalho em `/srv/jobdragon/` | Aponta para | O que é |
|---|---|---|
| `app/` | `/opt/jobdragon/` | a API (`app.jar` e as 3 últimas versões) |
| `config/` | `/etc/jobdragon/` | `api.env` com configuração e segredos (só root e o serviço leem) |
| `site/` | `/var/www/jobdragon/` | o painel (`atual` aponta para a versão no ar) |
| `certificado/` | `/etc/ssl/cloudflare/` | certificado de origem do Cloudflare |
| `nginx.conf` | `/etc/nginx/sites-available/jobdragon` | o site no Nginx |

Comandos do dia a dia:

```bash
jobdragon status      # situação da API, do site e do banco
jobdragon logs        # logs ao vivo (Ctrl+C sai)
jobdragon reiniciar   # reinicia a API
jobdragon config      # edita o api.env e reinicia
jobdragon versao      # versão no ar e anteriores
sudo jobdragon-configurar   # dados da vendedora e chaves de pagamento, sem abrir editor
```

Chave própria para cifrar os documentos pessoais (uma vez; só aplica se nenhum documento foi salvo ainda):
`sudo bash chave-documentos.sh`

Publicar versão nova (no seu computador, na raiz do repositório):
`scripts/servidor/publicar.sh jobdragon.works 8060`

## Regras do servidor (valem para todos os projetos)

- **Firewall (ufw):** entra só o SSH (porta 8060) e 80/443 vindos do Cloudflare. Todo site novo precisa
  estar no Cloudflare com a nuvem laranja; quem acessa direto pelo IP é recusado.
- **Nginx:** um arquivo por site em `/etc/nginx/sites-available/`, ligado com um link em `sites-enabled/`.
  O `00-padrao` recusa domínios sem site próprio. Depois de mexer: `sudo nginx -t && sudo systemctl reload nginx`.
- **PostgreSQL:** um banco e um usuário por projeto, só local (`sudo -u postgres psql`).
- **Serviços:** um serviço systemd por projeto, rodando com usuário próprio, nunca root.
- **IPs do Cloudflare:** atualizados todo mês por `/usr/local/sbin/cloudflare-ips` (cron em `/etc/cron.d/cloudflare-ips`).
- **Segurança:** atualizações automáticas ligadas; fail2ban bloqueia quem erra o SSH.
