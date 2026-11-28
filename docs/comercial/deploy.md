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

## Opção 2: publicar na internet com planos gratuitos

Os planos gratuitos mudam com o tempo: confira as condições de cada serviço antes de começar. Limitações comuns: a API "dorme" depois de alguns minutos sem uso (a primeira abertura demora) e, dormindo, a coleta automática e os lembretes não rodam.

| Parte | Exemplo de serviço com plano gratuito | Observação |
|---|---|---|
| Banco | Neon (PostgreSQL) | Pegue a URL de conexão JDBC com `sslmode=require` |
| API | Render (Web Service com Docker) | Usa `src/jobdragon-api/Dockerfile` |
| Painel | Cloudflare Pages ou Vercel (site estático) | Build `npm ci && npm run build` em `src/jobdragon-web`, pasta `dist` |

### Lista de segurança (obrigatória antes de publicar)

- [ ] `JOBDRAGON_ALLOWED_EMAILS` com o seu e-mail: sem isso, qualquer pessoa cria conta no seu servidor.
- [ ] `JOBDRAGON_JWT_SECRET` novo e aleatório (`openssl rand -base64 32`), guardado só nas variáveis da plataforma.
- [ ] Senha do banco forte e só nas variáveis da plataforma; nunca no repositório.
- [ ] HTTPS em tudo (as plataformas acima já entregam). `JOBDRAGON_SECURE_COOKIES=true` (padrão da imagem).
- [ ] O painel encaminha `/api/*` para a API (rewrite/proxy da plataforma), para o login e o cookie de sessão funcionarem no mesmo endereço. Se o painel e a API ficarem em endereços diferentes, ponha o endereço do painel em `JOBDRAGON_ALLOWED_ORIGINS`.
- [ ] O repositório continua privado (ou sem nenhum segredo, se ficar público).
- [ ] Para o MCP e o Congo usarem o servidor público: API em HTTPS e `JOBDRAGON_ALLOW_REMOTE=1` no MCP.

### Variáveis da API

| Variável | Valor |
|---|---|
| `JOBDRAGON_DB_URL` | `jdbc:postgresql://<host>/<banco>?sslmode=require` |
| `JOBDRAGON_DB_USER` e `JOBDRAGON_DB_PASSWORD` | Usuário e senha do banco |
| `JOBDRAGON_JWT_SECRET` | Segredo novo em Base64 (32 bytes ou mais) |
| `JOBDRAGON_ALLOWED_EMAILS` | Seu e-mail (vários separados por vírgula) |
| `JOBDRAGON_ALLOWED_ORIGINS` | Endereço do painel, se for diferente do da API |

A imagem já define `JOBDRAGON_ADDRESS=0.0.0.0` e `JOBDRAGON_FORWARD_HEADERS=native` (o HTTPS fica no proxy da plataforma).

### Encaminhar /api no painel

Exemplo para o Vercel (`vercel.json` dentro de `src/jobdragon-web`), trocando pelo endereço da sua API:

```json
{
  "rewrites": [
    { "source": "/api/:path*", "destination": "https://SUA-API.onrender.com/api/:path*" },
    { "source": "/(.*)", "destination": "/index.html" }
  ]
}
```

No Cloudflare Pages, o equivalente é um arquivo `_redirects` com `/api/* https://SUA-API.onrender.com/api/:splat 200` seguido de `/* /index.html 200`.

### Domínio: jobdragon.works

O painel (site estático) responde em `https://jobdragon.works` e encaminha `/api/*` para a API, então só o painel precisa do domínio. O `render.yaml` já declara `jobdragon.works` e `www.jobdragon.works` no site estático e usa o domínio em `JOBDRAGON_ALLOWED_ORIGINS` e `JOBDRAGON_URL_PUBLICA`.

Ordem certa:

1. Suba os serviços no Render pelo Blueprint (`render.yaml`). Em **Settings → Custom Domains** do site estático, confira que os dois domínios aparecem e anote o IP e o endereço `.onrender.com` que o Render mostrar.
2. Na Squarespace (**Domains → jobdragon.works → DNS → Custom records**), apague os registros padrão de site da Squarespace e crie:

| Tipo | Host | Valor | Para quê |
|---|---|---|---|
| A | `@` | o IP que o Render mostrar (hoje `216.24.57.1`) | domínio principal no Render |
| CNAME | `www` | o endereço do site no Render (ex.: `jobdragon.onrender.com`) | www, que o Render redireciona |
| CAA | `@` | `0 issue "letsencrypt.org"` | só as autoridades do Render emitem certificado |
| CAA | `@` | `0 issue "pki.goog; cansignhttpexchanges=yes"` | idem (Google Trust Services) |
| TXT | `@` | `v=spf1 -all` | ninguém envia e-mail como @jobdragon.works |
| TXT | `_dmarc` | `v=DMARC1; p=reject; adkim=s; aspf=s` | provedores recusam e-mail falso com o domínio |

   Não crie registro AAAA (o Render usa IPv4). Se um dia o domínio for **enviar** e-mail, troque o SPF e o DMARC pelos que o serviço de e-mail indicar.
3. Volte ao Render e clique em **Verify** nos dois domínios. O certificado HTTPS sai sozinho em alguns minutos.
4. No Paddle, aprove o domínio do site (exigência da conta de produção) e use `https://jobdragon.works/pagar` como link de pagamento padrão. No Mercado Pago e no Paddle, os avisos vão para `https://jobdragon.works/api/v1/publico/pagamentos/...` (ver `pagamentos.md`).

### O que não foi testado aqui

A imagem Docker não foi construída nesta máquina (sem Docker instalado), o Tailscale não foi testado (não está instalado aqui) e nenhum deploy foi feito: os serviços exigem contas que só você pode criar. Teste com cuidado e, se algo pedir pagamento, não continue.
