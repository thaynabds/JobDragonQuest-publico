# Painel de ADM (só no repositório privado)

Fase 1 entregue na #263. Código em `dev.jobdragonquest.comercial` (API) e `src/jobdragonquest-web/src/comercial` (painel).

## Primeira conta de Acesso Total

1. Crie a sua conta pelo site, com a sua senha (ninguém mais precisa saber).
2. No servidor, por SSH: `scripts/comercial/criar-acesso-total.sh seu-email@exemplo.com` e digite `SIM`.
3. Saia e entre de novo: o menu **Administração** aparece.

Nenhuma rota da API dá papel de equipe para si mesmo. Depois da primeira, as outras contas de Acesso Total são dadas pelo painel (com a senha de quem dá).

## Papéis

| Papel | Pode |
|---|---|
| Usuário | só a própria conta e "Falar com a equipe" |
| Suporte | ver contas, suspender e reativar quem é Usuário, responder chamados, ver e resolver alertas |
| Admin | tudo do Suporte, banir, mudar papel até Suporte, dar e tirar Cortesia, ver a auditoria |
| Acesso Total | tudo, inclusive dar Admin e Acesso Total (com a senha) |

Regras conferidas no servidor (lendo o banco a cada pedido, então rebaixar vale na hora):
- ninguém age sobre a própria conta nem sobre quem tem papel igual ou maior (só o Acesso Total muda outro Acesso Total);
- sempre sobra pelo menos uma conta de Acesso Total;
- token pessoal (MCP, extensão) nunca administra nada;
- a listagem mostra só cadastro, plano e situação: nunca currículo, candidaturas ou mensagens.

## Suspensão e banimento

Com motivo obrigatório (a pessoa vê) e prazo opcional. Vale na hora, mesmo com o token antigo. A pessoa ainda entra, vê a faixa com o motivo, os avisos, pode apagar a conta e falar com a equipe; MCP e extensão param.

## Cortesia

Admin ou Acesso Total escolhe o plano (Essencial, Pro ou Elite), o motivo e um prazo opcional. Aparece na listagem como "(Cortesia)". Os limites por plano entram junto com a cobrança.

## Central de mensagens

A pessoa abre um chamado em **Falar com a equipe**. A equipe recebe aviso no sino, responde em **Administração > Chamados** e a pessoa recebe aviso. Limites: 10 mensagens por hora e 5 chamados por dia por pessoa. O texto é sempre mostrado como texto.

## Alertas

A cada 10 minutos, só com contagens e horários: 5 ou mais senhas erradas na mesma conta em 1 hora, reuso de sessão (token roubado) e 200 ou mais candidaturas em 1 hora. Cada alerta aparece uma vez; a equipe marca como resolvido. Desligar: `JOBDRAGONQUEST_ALERTAS_ENABLED=false`.

## Auditoria

Toda ação da equipe fica em `audit_log` com ação `admin.*`, autor, conta e motivo. O painel só lê.

Desde a #265, a auditoria é encadeada por hash (cada registro guarda o hash do anterior) e, no PostgreSQL, um gatilho recusa UPDATE, DELETE e TRUNCATE. Em **Administração > Auditoria**, o Acesso Total clica em **Verificar a cadeia**: o painel diz se está íntegra e mostra o hash mais recente. Guarde esse hash fora do servidor de vez em quando (no seu computador ou junto do backup): se alguém com acesso total ao servidor reescrever a auditoria, o hash guardado não vai bater.

## Cota de arquivos

Padrão de 25 MB por conta (`JOBDRAGONQUEST_STORAGE_QUOTA`). Admin ou Acesso Total muda a cota de uma conta na tela dela (1 a 200 MB; vazio volta para o padrão). O teto de 200 MB protege o servidor, porque o "baixar todos os meus dados" monta o ZIP em memória.

## Fica para a fase 2

- verificação em duas etapas obrigatória para Suporte, Admin e Acesso Total;
- acesso assistido com prazo, liberado pela própria pessoa;
- mais detectores de alerta (muitas contas pelo mesmo IP, troca de e-mail seguida de exportação, estornos);
- trava contra dois Acessos Totais se rebaixarem ao mesmo tempo (hoje a chance é mínima, mas existe).
