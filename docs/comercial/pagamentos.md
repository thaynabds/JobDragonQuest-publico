# Pagamentos e páginas legais

Brasil: **Mercado Pago** (Pix, boleto e cartão). Exterior: **Paddle** (cartão, PayPal, Apple Pay e Google Pay na moeda do cliente).
O Paddle é o vendedor oficial (*merchant of record*): ele cobra, emite o recibo e recolhe o IVA, VAT, GST e sales tax de cada país.
Você não precisa se registrar em fisco estrangeiro. O imposto brasileiro sobre o que você recebe continua sendo seu (fale com um contador).

Nenhum número de cartão passa pelo Job Dragon. Chaves e segredos ficam **só** em variáveis do servidor.

## Variáveis do servidor

| Variável | O que é | Onde pegar |
|---|---|---|
| `JOBDRAGON_URL_PUBLICA` | Endereço do painel: `https://jobdragon.works` (já no `render.yaml`) | — |
| `JOBDRAGON_MP_ACCESS_TOKEN` | Access token de produção (ou `TEST-…` para testar) | Mercado Pago Developers → sua aplicação → Credenciais |
| `JOBDRAGON_MP_WEBHOOK_SECRET` | Assinatura secreta dos avisos | Mercado Pago Developers → Webhooks |
| `JOBDRAGON_PADDLE_API_KEY` | Chave de API (secreta) | Paddle → Developer tools → Authentication |
| `JOBDRAGON_PADDLE_CLIENT_TOKEN` | Client-side token (público) | Paddle → Developer tools → Authentication |
| `JOBDRAGON_PADDLE_WEBHOOK_SECRET` | Segredo do destino de notificações | Paddle → Developer tools → Notifications |
| `JOBDRAGON_PADDLE_AMBIENTE` | `sandbox` (teste) ou `production` | — |
| `JOBDRAGON_PADDLE_PRECO_ESSENCIAL` / `_PRO` / `_ELITE` | Id de cada preço (`pri_…`) | Paddle → Catalog → Products |
| `JOBDRAGON_LEGAL_NOME` / `_DOCUMENTO` / `_EMAIL` / `_CIDADE` | Quem responde pelo serviço nos Termos e na Política | você |
| `JOBDRAGON_TERMOS_VERSAO` | Versão dos Termos (mude ao alterar o texto: todos aceitam de novo antes de pagar) | — |

Provedora sem as variáveis fica desligada: o botão mostra "Em breve" e a API responde 503.

## Mercado Pago

1. Crie a aplicação em Mercado Pago Developers (produto: **Pagamentos on-line / Checkout Pro** e **Assinaturas**).
2. Em **Webhooks**, cadastre `https://jobdragon.works/api/v1/publico/pagamentos/mercadopago` com os eventos **Pagamentos** e **Planos e assinaturas**. Copie a assinatura secreta.
3. Teste com as credenciais de teste e as contas de teste do próprio Mercado Pago antes de trocar para produção.

## Paddle

1. Crie a conta no **sandbox** (sandbox-login.paddle.com) para testar; a de produção passa por verificação do site, que precisa ter preços, Termos, Política e reembolso visíveis.
2. **Catalog → Products**: um produto por plano (Essencial, Pro, Elite), cada um com preço mensal recorrente. Sugestão inicial: US$ 14 / 24 / 39.
3. **Checkout → Checkout settings → Default payment link**: `https://jobdragon.works/pagar`.
4. **Developer tools → Notifications**: destino `https://jobdragon.works/api/v1/publico/pagamentos/paddle` com os eventos `subscription.*`.

## Como o sistema se protege

- Aviso sem assinatura HMAC válida, ou com mais de 5 minutos, recebe 401 e não muda nada.
- O estado do pagamento do Mercado Pago é sempre consultado na API dele; valor e moeda são conferidos com o preço do plano.
- O plano do Paddle sai do id do preço (só os seus três contam) e a conta sai do dado gravado pelo servidor na transação.
- Cada aviso é processado uma vez só, mesmo que a provedora reenvie.
- Comprar e cancelar exigem a sessão do painel: token de integração e IA ligada por MCP não compram.
- Sem aceite da versão atual dos Termos, não há cobrança. O aceite fica registrado (versão e data) e vai no "baixar meus dados".

## Antes de vender (o que este código ainda não faz)

- Limites por plano (perfis, currículos por mês) e o teste grátis de 5 dias anunciados na página de apresentação.
- Revisão jurídica dos Termos e da Política (o texto é um rascunho bem fundamentado, não um parecer).
