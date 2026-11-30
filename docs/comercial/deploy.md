# Deploy opcional

O Job Dragon foi feito para rodar no seu computador (`scripts/instalar.sh`), sem deploy e sem custo. Publicar na internet é opcional e só vale a pena se você precisar abrir o painel fora de casa. Este guia só usa opções **gratuitas**: se algum serviço pedir pagamento ou cartão para continuar, pare e escolha outra opção.

## Opção 1 (recomendada): continuar local e abrir pelo celular

Nada fica exposto na internet.

1. Instale o [Tailscale](https://tailscale.com/pricing) (plano pessoal gratuito) no computador e no celular, entrando com a mesma conta.
2. No computador, exponha o painel só para a sua rede privada do Tailscale: `tailscale serve --bg 5173`. Anote o endereço que ele mostrar, por exemplo `https://meu-pc.minha-rede.ts.net`.
3. Suba o Job Dragon aceitando esse endereço (troque pelo seu):

   ```bash
   scripts/iniciar.sh parar
   JOBDRAGON_ALLOWED_HOSTS=meu-pc.minha-rede.ts.net \
   JOBDRAGON_ALLOWED_ORIGINS=http://127.0.0.1:5173,https://meu-pc.minha-rede.ts.net \
   scripts/iniciar.sh
   ```

   `JOBDRAGON_ALLOWED_HOSTS` deixa o painel responder por esse nome; `JOBDRAGON_ALLOWED_ORIGINS` deixa o login funcionar a partir dele.
4. No celular, abra o endereço do passo 2.

Os avisos chegam enquanto o painel estiver aberto. Com o painel fechado, use o plugin do Congo Grey Parrot (`scripts/conectar-congo.sh`) para receber por mensagem direta no Discord, também de graça.

## Opção 2: publicar num servidor próprio

Para abrir de qualquer lugar, use um servidor Linux (Ubuntu) atrás do **Cloudflare** (plano gratuito), como faz o jobdragon.works. O passo a passo completo, com instalador de um comando, está em [servidor-producao.md](servidor-producao.md): Nginx com Certificado de Origem do Cloudflare e Authenticated Origin Pulls, firewall que só aceita o Cloudflare, PostgreSQL local, serviço systemd blindado e backup cifrado.

### Lista de segurança (obrigatória antes de publicar)

- [ ] `JOBDRAGON_ALLOWED_EMAILS` com o seu e-mail: sem isso, qualquer pessoa cria conta no seu servidor.
- [ ] `JOBDRAGON_JWT_SECRET` novo e aleatório (`openssl rand -base64 32`), guardado só no `/etc/jobdragon/api.env` do servidor.
- [ ] Senha do banco forte e só no `/etc/jobdragon/api.env`; nunca no repositório.
- [ ] HTTPS em tudo (Cloudflare na frente e Certificado de Origem no Nginx). `JOBDRAGON_SECURE_COOKIES=true`.
- [ ] O repositório continua privado (ou sem nenhum segredo, se ficar público).
- [ ] Para o MCP e o Congo usarem o servidor público: API em HTTPS e `JOBDRAGON_ALLOW_REMOTE=1` no MCP.

### Variáveis da API

| Variável | Valor |
|---|---|
| `JOBDRAGON_DB_URL` | `jdbc:postgresql://127.0.0.1:5432/jobdragon` (o instalador preenche) |
| `JOBDRAGON_DB_USER` e `JOBDRAGON_DB_PASSWORD` | Usuário e senha do banco |
| `JOBDRAGON_JWT_SECRET` | Segredo novo em Base64 (32 bytes ou mais) |
| `JOBDRAGON_ALLOWED_EMAILS` | Seu e-mail (vários separados por vírgula) |
| `JOBDRAGON_ALLOWED_ORIGINS` | Endereço do painel, se for diferente do da API |

O instalador do servidor já define `JOBDRAGON_ADDRESS=127.0.0.1` e `JOBDRAGON_FORWARD_HEADERS=native` (o HTTPS fica no Nginx e no Cloudflare), e o Nginx encaminha `/api/*` para a API no mesmo endereço do painel.

### Domínio: jobdragon.works

O domínio está no **Cloudflare**. O caminho recomendado é o servidor próprio descrito em [servidor-producao.md](servidor-producao.md): Nginx com Certificado de Origem do Cloudflare e Authenticated Origin Pulls, firewall que só aceita o Cloudflare, backup cifrado e DNS/SPF/DMARC no painel do Cloudflare.

### O que não foi testado aqui

O Tailscale não foi testado (não está instalado aqui). O servidor próprio foi testado de verdade no jobdragon.works (Ubuntu 26.04, Nginx 1.28, PostgreSQL 18). Se algo pedir pagamento, não continue.
