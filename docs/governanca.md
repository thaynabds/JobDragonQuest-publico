# Governança: repositório principal e espelho público

## Os dois repositórios

| Repositório | Visibilidade | O que tem |
|---|---|---|
| `thaynabds/JobDragonQuest` | privado | onde o trabalho acontece: issues, branches de trabalho, PRs, revisões e CI de cada PR |
| [`thaynabds/JobDragonQuest-publico`](https://github.com/thaynabds/JobDragonQuest-publico) | público | espelho: só `main`, `develop` e as tags `vX.Y.Z`, com o mesmo conteúdo menos o código comercial e o CI rodando de novo |

**Por quê.** O repositório principal guarda, fora dos arquivos versionados, anotações de trabalho e dados de teste da
autora que não devem ser públicos. Reescrever o histórico do principal arriscaria perder rastreabilidade; por isso o
público é um espelho de histórico limpo, publicado por `scripts/publicar-espelho.sh`, que recusa enviar se:

1. a árvore de trabalho não estiver limpa;
2. a auditoria de vazamento (`scripts/verificar/vazamento.mjs`: segredos, dados pessoais, metadados e logs) falhar;
3. algum commit ou tag tiver e-mail que não seja o endereço privado do GitHub;
4. algum commit trouxer as notas internas.

Branches de trabalho, stashes e arquivos ignorados nunca vão para o espelho, e o envio não usa `--force`.

## Código comercial fica só no principal

A versão hospedada do JobDragonQuest tem partes comerciais (administração, planos, cobrança e regras antiabuso) que não
vão para o espelho. As pastas estão listadas num lugar só, em `scripts/espelho-comercial.mjs`:

- API: o pacote `dev.jobdragonquest.comercial` (código e testes) e as migrações em `db/migration-comercial`;
- painel e MCP: a pasta `src/comercial`;
- documentação: `docs/comercial`;
- scripts do servidor da versão hospedada: `scripts/comercial`.

O espelho recebe a árvore de `main` e `develop` sem essas pastas, e a auditoria de vazamento roda nessa árvore filtrada.
Para a versão pública continuar compilando sozinha, **o núcleo nunca depende do código comercial**: o CI roda
`node scripts/espelho-comercial.mjs verificar` e falha se algum arquivo fora dessas pastas importar o pacote ou a pasta
comercial. As únicas ligações aceitas funcionam mesmo sem a pasta: o Spring encontra o pacote pela varredura de
componentes, o `application.yml` pode listar `classpath:db/migration-comercial` (o Flyway ignora local que não existe) e o
painel e o MCP carregam telas e ferramentas com `import.meta.glob("./comercial/...")`, que fica vazio sem a pasta.
As migrações comerciais usam números a partir de `V1000`, para nunca disputar a numeração com as do núcleo.

## Como auditar o processo pelo espelho

O GitHub não copia issues nem PRs entre repositórios. A evidência fica no próprio espelho:

- **Issues e PRs:** [historico-issues-prs.md](historico-issues-prs.md), exportado do principal a cada release, com
  número, título, estado, datas, branch de origem e destino e a issue que cada PR fecha.
- **Commits do espelho:** a partir da v0.6.0, cada publicação é um commit novo com o conteúdo auditado, sem o histórico do principal. Os commits anteriores continuam como estavam.
- **Commits:** Conventional Commits citando a issue (`feat(sources): ... (#9)`), conferidos no CI de cada PR por
  `scripts/verificar/commits.mjs`.
- **Versões:** tags anotadas SemVer, uma página de Release por versão nos dois repositórios e o [CHANGELOG](../CHANGELOG.md).
- **Rastreabilidade:** cada requisito em [requisitos.md](requisitos.md) aponta a issue e o teste que o comprovam.

## Git Flow

O fluxo completo (nomes de branch, commits, PRs, releases e hotfixes) está no [CONTRIBUTING](../CONTRIBUTING.md).

## Proteção das branches

Não há proteção técnica de branch configurada nos repositórios: a regra "nada direto na `main` nem na `develop`, só por
PR com CI verde" é de processo. A conferência é feita por `scripts/verificar/git-flow.mjs`, que confere se cada commit da
`main` chegou por merge de PR e se cada PR de trabalho fecha uma issue, e pela tabela de PRs do [histórico](historico-issues-prs.md).
