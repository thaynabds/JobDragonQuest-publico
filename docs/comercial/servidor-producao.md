# Produção num servidor próprio atrás do Cloudflare

Stack real do Job Dragon: API **Spring Boot 4 (Java 21)** num `.jar`, painel **React/Vite** estático (SPA, sem SSR), **PostgreSQL 16**, OCR opcional com **Tesseract**. Sem Redis, sem fila, sem WebSocket nem SSE. Serviços externos: **Mercado Pago** e **Paddle** (pagamentos), **MyMemory** (tradução opcional), APIs públicas de vagas e, no navegador da pessoa, a IA que ela escolher. E-mail transacional por **SMTP** de qualquer provedor (confirmar e-mail, redefinir senha, aviso de senha trocada).

Modelo: **Nginx** (HTTPS de origem, arquivos do painel, proxy de `/api`) → **systemd** (API em `127.0.0.1:8080`) → **PostgreSQL** (só `localhost`). Os arquivos prontos estão em `scripts/servidor/`.

Troque `SEU_USUARIO`, `IP_DO_SERVIDOR` e `2222` (porta do SSH) pelos seus valores.

## 1. Blindagem do servidor (Ubuntu 24.04)

```bash
sudo apt update && sudo apt -y full-upgrade
sudo apt -y install nginx postgresql openjdk-21-jre-headless ufw fail2ban unattended-upgrades age rclone curl tesseract-ocr tesseract-ocr-por
sudo dpkg-reconfigure -plow unattended-upgrades
```

SSH só com chave, sem root, em porta própria (teste o login com a chave numa segunda janela **antes** de fechar a atual):

```bash
sudo tee /etc/ssh/sshd_config.d/10-jobdragon.conf >/dev/null <<'EOF'
Port 2222
PermitRootLogin no
PasswordAuthentication no
KbdInteractiveAuthentication no
PubkeyAuthentication yes
MaxAuthTries 3
AllowUsers SEU_USUARIO
EOF
sudo systemctl restart ssh
```

Firewall: SSH aberto, 80/443 **só para os IPs do Cloudflare**, e nada mais (8080 e 5432 ficam fechadas para a internet):

```bash
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow 2222/tcp comment ssh
sudo ufw --force enable
sudo scripts/servidor/cloudflare-ips.sh
echo '0 4 1 * * root /opt/jobdragon/cloudflare-ips.sh >> /var/log/cloudflare-ips.log 2>&1' | sudo tee /etc/cron.d/jobdragon-cloudflare-ips
sudo install -m 750 scripts/servidor/cloudflare-ips.sh /opt/jobdragon/cloudflare-ips.sh
sudo ufw status verbose
```

PostgreSQL só local, com senha forte para o papel da aplicação:

```bash
sudo sed -i "s/^#\?listen_addresses.*/listen_addresses = 'localhost'/" /etc/postgresql/16/main/postgresql.conf
sudo systemctl restart postgresql
SENHA="$(openssl rand -base64 36 | tr -dc 'A-Za-z0-9' | cut -c1-32)"
sudo -u postgres psql -v ON_ERROR_STOP=1 -c "CREATE ROLE jobdragon LOGIN PASSWORD '$SENHA'" -c "CREATE DATABASE jobdragon OWNER jobdragon"
echo "Guarde para o api.env: JOBDRAGON_DB_PASSWORD=$SENHA"
```

Usuário e pastas da aplicação:

```bash
sudo useradd --system --home /opt/jobdragon --shell /usr/sbin/nologin jobdragon
sudo mkdir -p /opt/jobdragon /etc/jobdragon /var/www/jobdragon/releases /etc/ssl/cloudflare
sudo chown jobdragon:jobdragon /opt/jobdragon
```

Variáveis de produção (veja a lista completa na seção 4) em `/etc/jobdragon/api.env`:

```bash
sudo install -m 640 -o root -g jobdragon /dev/null /etc/jobdragon/api.env
sudo nano /etc/jobdragon/api.env
```

Serviço da API e Nginx:

```bash
sudo cp scripts/servidor/jobdragon-api.service /etc/systemd/system/
sudo systemctl daemon-reload && sudo systemctl enable jobdragon-api
sudo cp scripts/servidor/nginx-cabecalhos.conf /etc/nginx/snippets/jobdragon-cabecalhos.conf
sudo cp scripts/servidor/nginx-jobdragon.conf /etc/nginx/sites-available/jobdragon
sudo ln -sf /etc/nginx/sites-available/jobdragon /etc/nginx/sites-enabled/jobdragon
sudo rm -f /etc/nginx/sites-enabled/default
```

Certificados (painel do Cloudflare, seção 3): salve o **Origin Certificate** em `/etc/ssl/cloudflare/jobdragon.works.pem`, a chave em `jobdragon.works.key` (`chmod 600`) e a CA do **Authenticated Origin Pulls** em `origin-pull-ca.pem`:

```bash
sudo curl -fsSo /etc/ssl/cloudflare/origin-pull-ca.pem https://developers.cloudflare.com/ssl/static/authenticated_origin_pull_ca.pem
sudo chmod 600 /etc/ssl/cloudflare/jobdragon.works.key
sudo nginx -t && sudo systemctl reload nginx
```

Primeira publicação (do seu computador, na raiz do repositório). O script compila, envia, troca o painel de forma atômica, reinicia a API, confere o health e volta sozinho para a versão anterior se falhar. Com uma instância só, a API fica fora por uns 20 segundos durante a troca:

```bash
scripts/servidor/publicar.sh SEU_USUARIO@IP_DO_SERVIDOR 2222
```

Conta de Acesso Total (a sua): crie a conta pelo site, depois no servidor rode `scripts/comercial/criar-acesso-total.sh` e **ative a verificação em duas etapas logo em seguida** (Configurações). Sem 2FA, o painel da equipe fica bloqueado.

## 2. Backup automático e restauração

Uma vez, no seu computador (a chave privada **nunca** vai para o servidor; guarde-a num gerenciador de senhas e num pendrive):

```bash
age-keygen -o jobdragon-backup.key
grep 'public key' jobdragon-backup.key | awk '{print $4}'   # copie esta linha
```

No servidor:

```bash
echo 'COLE_A_CHAVE_PUBLICA_age1...' | sudo tee /etc/jobdragon/backup.age.pub
sudo rclone config        # novo remoto "r2": Cloudflare R2, chave de API do R2 restrita ao bucket jobdragon-backups
sudo install -m 750 scripts/servidor/backup.sh /usr/local/sbin/jobdragon-backup
sudo /usr/local/sbin/jobdragon-backup           # primeiro teste
echo '15 3 * * * root /usr/local/sbin/jobdragon-backup >> /var/log/jobdragon-backup.log 2>&1' | sudo tee /etc/cron.d/jobdragon-backup
```

Alerta se o backup parar: crie um check gratuito no Healthchecks.io e acrescente `JOBDRAGON_BACKUP_PING=https://hc-ping.com/SEU-UUID` antes do comando no cron.

Teste de restauração (faça todo mês, num banco de teste):

```bash
sudo scripts/servidor/restaurar.sh jobdragon-AAAAMMDDTHHMMSSZ.dump.age ./jobdragon-backup.key jobdragon_teste
```

Emergência (substitui produção):

```bash
sudo systemctl stop jobdragon-api
sudo scripts/servidor/restaurar.sh jobdragon-AAAAMMDDTHHMMSSZ.dump.age ./jobdragon-backup.key jobdragon
sudo systemctl start jobdragon-api
```

## 3. Painel do Cloudflare

**SSL/TLS**
- Modo **Full (strict)**.
- **Origin Server → Create Certificate** para `jobdragon.works` e `*.jobdragon.works` (15 anos). Instale no servidor (seção 1).
- **Authenticated Origin Pulls**: ligado. É o que impede alguém de achar o IP e falar direto com o servidor.
- **Edge Certificates**: Always Use HTTPS ligado; Minimum TLS 1.2; HSTS com max-age de 6 meses e includeSubDomains, **sem preload** no começo.

**DNS** (com nuvem laranja = proxied)
- `A` `jobdragon.works` → IP do servidor (proxied). `AAAA` só se o servidor tiver IPv6 configurado.
- `CNAME` `www` → `jobdragon.works` (proxied).
- **E-mail** (o Job Dragon envia confirmação de e-mail e redefinição de senha). Escolha um provedor com plano gratuito, por exemplo **Brevo** (300 e-mails/dia) ou **Resend** (3.000/mês), verifique o domínio `jobdragon.works` no painel dele e crie no Cloudflare **exatamente** os registros que ele mostrar (nuvem **cinza**, sem proxy):
  - `TXT` `@`: o SPF dele (ex.: Brevo `v=spf1 include:spf.brevo.com -all`). Só pode existir **um** SPF no domínio.
  - `TXT` ou `CNAME` do **DKIM** (nome e valor dados pelo provedor).
  - `TXT` `_dmarc`: comece com `v=DMARC1; p=quarantine; adkim=s; aspf=s; rua=mailto:SEU_EMAIL` por duas semanas e passe para `p=reject` quando os relatórios estiverem limpos.
  - Enquanto o provedor não estiver configurado, deixe `v=spf1 -all` e `v=DMARC1; p=reject`, para ninguém mandar e-mail falso em nome do domínio.
  - Depois, preencha `JOBDRAGON_SMTP_*` e `JOBDRAGON_EMAIL_REMETENTE` com os dados de SMTP do provedor e reinicie a API. Teste pelo "Esqueceu sua senha?".
- Não crie CAA à mão: com o proxy, quem emite o certificado é o Cloudflare.

**Cache** (Rules → Cache Rules)
1. `URI Path starts with /assets/` → Eligible for cache, Edge TTL 1 mês (os nomes têm hash).
2. `URI Path starts with /api/` **ou** `URI Path equals /actuator/health` → **Bypass cache**.

**Segurança**
- **WAF → Rate limiting rules** (o plano gratuito tem 1 regra): `URI Path starts with /api/v1/auth/` com mais de 20 requisições em 10 s por IP → Block por 10 s. A API também limita por conta e por IP.
- **Bot Fight Mode: desligado.** No plano gratuito ele não tem exceção por caminho e pode bloquear os avisos do Mercado Pago e do Paddle. Os avisos já são conferidos por assinatura HMAC, e o resto tem limites na API.
- Se houver ataque, **Under Attack Mode** temporário.

## 4. Go-live: variáveis e URLs

`/etc/jobdragon/api.env` (gere os segredos com `openssl rand -base64 32`):

```
JOBDRAGON_DB_URL=jdbc:postgresql://127.0.0.1:5432/jobdragon
JOBDRAGON_DB_USER=jobdragon
JOBDRAGON_DB_PASSWORD=
JOBDRAGON_JWT_SECRET=
JOBDRAGON_TOTP_KEY=
JOBDRAGON_ALLOWED_ORIGINS=https://jobdragon.works
JOBDRAGON_SECURE_COOKIES=true
JOBDRAGON_ADDRESS=127.0.0.1
JOBDRAGON_PORT=8080
JOBDRAGON_FORWARD_HEADERS=native
JOBDRAGON_ALLOWED_EMAILS=
JOBDRAGON_CADASTROS_POR_IP_HORA=5
JOBDRAGON_URL_PUBLICA=https://jobdragon.works
JOBDRAGON_SMTP_HOST=
JOBDRAGON_SMTP_PORT=587
JOBDRAGON_SMTP_USUARIO=
JOBDRAGON_SMTP_SENHA=
JOBDRAGON_EMAIL_REMETENTE=Job Dragon <nao-responda@jobdragon.works>
JOBDRAGON_MP_ACCESS_TOKEN=
JOBDRAGON_MP_WEBHOOK_SECRET=
JOBDRAGON_PADDLE_API_KEY=
JOBDRAGON_PADDLE_CLIENT_TOKEN=
JOBDRAGON_PADDLE_WEBHOOK_SECRET=
JOBDRAGON_PADDLE_AMBIENTE=production
JOBDRAGON_PADDLE_PRECO_ESSENCIAL=
JOBDRAGON_PADDLE_PRECO_PRO=
JOBDRAGON_PADDLE_PRECO_ELITE=
JOBDRAGON_LEGAL_NOME=
JOBDRAGON_LEGAL_DOCUMENTO=
JOBDRAGON_LEGAL_EMAIL=
JOBDRAGON_LEGAL_CIDADE=
JOBDRAGON_TERMOS_VERSAO=2026-11-26
```

URLs para cadastrar nas provedoras:

| Onde | URL |
|---|---|
| Mercado Pago → Webhooks (Pagamentos; Planos e assinaturas) | `https://jobdragon.works/api/v1/publico/pagamentos/mercadopago` |
| Paddle → Notifications (`subscription.*`) | `https://jobdragon.works/api/v1/publico/pagamentos/paddle` |
| Paddle → Default payment link | `https://jobdragon.works/pagar` |
| Paddle → domínio aprovado | `jobdragon.works` |

Não há login social (OAuth) no Job Dragon, então nenhuma URL de retorno de OAuth precisa ser cadastrada.

Conferência final:

```bash
curl -sI https://jobdragon.works | grep -iE 'strict-transport|x-frame|content-security'
curl -s https://jobdragon.works/actuator/health
curl -s -o /dev/null -w '%{http_code}\n' https://jobdragon.works/actuator/prometheus   # deve ser 404
curl -s -o /dev/null -w '%{http_code}\n' --max-time 5 https://IP_DO_SERVIDOR -k          # deve falhar (sem Cloudflare)
```
