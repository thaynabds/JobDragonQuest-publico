<p align="center">
  <img src="docs/assets/logo.png" alt="Logo do Job Dragon: dragão roxo com fone e notebook acompanhando candidaturas" width="220">
</p>

# Job Dragon

**Queime as etapas da sua procura por vagas.**

> Idioma: **Português** | [English](README.en.md) | [Español](README.es.md)

[![Versão](https://img.shields.io/badge/vers%C3%A3o-0.9.1-7c3aed)](https://github.com/thaynabds/JobDragonQuest-publico/releases/tag/v0.9.1)
[![Licença](https://img.shields.io/badge/licen%C3%A7a-todos%20os%20direitos%20reservados-6b7280)](#licença)
[![CI](https://github.com/thaynabds/JobDragonQuest-publico/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/thaynabds/JobDragonQuest-publico/actions/workflows/ci.yml)
[![Testes](https://img.shields.io/badge/testes-519%20passando%20(API%20315%20%2B%20painel%20150%20%2B%20MCP%2028%20%2B%20Congo%2012%20%2B%20extens%C3%A3o%2013)-16a34a)](#qualidade-e-segurança)
[![Java](https://img.shields.io/badge/Java-21-ea580c)](src/jobdragon-api)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-16a34a)](src/jobdragon-api)
[![React](https://img.shields.io/badge/React-19-0891b2)](src/jobdragon-web)

**Plataforma de busca de emprego no ar em [jobdragon.works](https://jobdragon.works): encontra vagas, mostra a compatibilidade e se candidata por você, no Brasil e no exterior.**

**Autora:** [Thayná Batista da Silva](https://github.com/thaynabds) · **Repositório:** [público](https://github.com/thaynabds/JobDragonQuest-publico) · **Versão:** 0.9.1

## Usar agora

O Job Dragon está no ar em **[https://jobdragon.works](https://jobdragon.works)**, aberto a clientes: crie a conta e use todos os recursos por **5 dias grátis**, sem cartão. Depois, escolha um plano (Essencial, Pro ou Elite) pelo Mercado Pago, no Brasil, ou pelo Paddle, no exterior. Este repositório é o código-fonte, publicado só para leitura.

**Este código é só para leitura.** Não há licença para instalar, executar, copiar, modificar ou hospedar o Job Dragon, nem para usá-lo no treino de IA (veja [Licença](#licença)). A extensão do navegador também é distribuída só para quem usa a versão oficial.

## O problema

Quem procura emprego em tecnologia se candidata por muitos canais ao mesmo tempo: LinkedIn, Gupy, Greenhouse, sites de empresas, publicações no Instagram, grupos do Facebook, e-mail e indicação. Cada canal avisa (ou não) o andamento de um jeito. O resultado é vaga compatível passando despercebida, processo esquecido e candidatura feita sem entender os requisitos.

O Job Dragon junta tudo numa central única e explicável:
- **vigia** sites, ATS e redes sociais, vários de uma vez e para vários perfis;
- **analisa** a compatibilidade de cada vaga com cada perfil, mostrando o motivo de cada requisito;
- **acompanha** todas as candidaturas, de qualquer origem, pela evidência;
- **mostra** o que depende de você.

## Funcionalidades

### Implementado (v0.9.1)

| Área | O que faz |
|---|---|
| Currículo e carreira | Prévia em tempo real, escolha do que aparece, download em Word, assistentes de carreira e chat com a IA dentro do painel (Ollama gratuito no seu computador, ou Anthropic/OpenAI com a sua chave), além da IA ligada por MCP e base de perguntas de triagem |
| Concursos | Etapas e prazos, páginas oficiais vigiadas, leitura de PDFs, possíveis menções por nome e inscrição e aviso quando um documento não pôde ser lido |
| Idiomas | Busca em português, inglês e espanhol; painel completo nesses três e telas principais em francês, italiano, chinês, japonês, hindi, árabe, bengali, russo e indonésio |
| Documentos | Currículos com versão, cartas, certificados e anexos de candidatura (até 5 MB, tipo conferido pelo conteúdo, só a sua conta vê). Atualize o currículo mandando um certificado em PDF, um Word, um link ou uma foto: o texto é lido no seu computador (PDF com Apache PDFBox, foto com Tesseract se instalado ou pela sua IA) e vira uma proposta de item que você confere antes de entrar no perfil |
| Currículo e carreira | Currículo do perfil, geral ou ajustado à vaga (só reordena e destaca, nunca inventa), pronto para imprimir em PDF pelo navegador; carta por vaga; preparação de entrevista; competências mais pedidas e faixa salarial a partir das vagas coletadas. Tudo local e gratuito |
| Contas | Cadastro e login com Argon2id, sessão de 15 minutos renovada por refresh token rotativo (revoga tudo se for roubado), bloqueio após tentativas erradas |
| Conta e ajuda | Ver senha ao digitar, permanecer conectado, alterar nome, e-mail e senha, códigos de recuperação, tokens sem validade, menu recolhido, botão "i" nos campos e aviso de versão nova |
| Documentos e moedas | Lê PDF, Word, ODT, Excel, ODS, CSV, Markdown e fotos, separa o currículo em itens para conferir; currículo e carta no idioma da vaga; conversor de moedas |
| Perfis | Vários perfis independentes e completos: título profissional, resumo, cargo atual, cidade, estado e país, países onde pode trabalhar e necessidade de visto, disponibilidade (data, aviso prévio, viagens, mudança de cidade), tipos de contrato (CLT, PJ, estágio, trainee, aprendiz e outros), modalidades, pretensão e salário atual por período e moeda, links profissionais, palavras e empresas a evitar, setores, **senioridade de jovem aprendiz a executivo** (13 níveis), **competências com nível e tempo em anos, meses e dias**, **idiomas digitados por extenso** (inclusive Libras) com nível CEFR, histórico detalhado (experiência, formação com grau e situação, cursos com carga horária, certificações com credencial e validade, projetos, voluntariado, prêmios e publicações), carta de apresentação padrão e respostas prontas para formulários. Dado sensível (PcD) só se você quiser |
| Fontes vigiadas | Cadastro e edição **em lote**, cada fonte ligada a **um ou mais perfis**. **Coleta automática** pelas APIs públicas do Greenhouse, Lever, SmartRecruiters e Ashby, com agendador em segundo plano, recuo após falhas, histórico e uma coleta por vez. **Lembretes** para LinkedIn, Instagram, Facebook, Gupy e outras plataformas que não permitem coleta automática |
| Vagas | Cadastro manual ou por coleta, com deduplicação por URL canônica e por empresa, cargo e local. Tecnologias citadas na descrição viram requisitos Favoritas e busca por vagas parecidas (com as favoritas ou com as últimas candidaturas), com nota de semelhança ajustável e explicação. Cadastro pelo link da vaga (lê os dados estruturados da página, com proteção contra acesso à rede interna) e importação do histórico por CSV sem duplicar. |
| Compatibilidade | Nota de 0 a 100 com o motivo de cada requisito. Impedimentos eliminatórios separados da nota: modalidade, cidade, idioma, senioridade e os filtros do perfil (empresas e palavras excluídas, palavras obrigatórias, tipo de contrato, país de trabalho, salário mínimo). A coleta automática já descarta o que está fora das preferências. APPLY só com todos os obrigatórios atendidos. Escolha automática do melhor perfil Na vaga: "Analisar perguntas e respostas" (respostas tiradas do perfil, com o que falta marcado, sem inventar) e "Revisar candidatura antes de enviar". |
| Candidaturas | Central de candidaturas de qualquer origem, com 19 etapas. Cada mudança tem origem, evidência e confiança. Dúvida vira sugestão. Silêncio nunca vira reprovação. Sem duplicatas Seleção de várias no quadro para mudar a etapa ou descartar de uma vez. Contatos de recrutadores e gestores em cada candidatura: registrar uma conversa leva a candidatura para Contato com recrutador. Cada perfil escolhe o que fazer com vaga compatível: só guardar, mandar para a fila de revisão (aprovar ou descartar, uma a uma ou em lote) ou já deixar preparada. Nada é enviado sozinho. |
| Avisos | **Pop-up no painel** (prioridade alta fica até fechar), **notificação do sistema** e **som**, sino com contador e histórico, e tela de configuração. Avisos gerados pela API para mudanças de etapa feitas por e-mail, agente ou sistema, ações exigidas, testes técnicos, lembretes de entrevista e prazo com antecedência configurável, sugestões, fontes com falha ou a conferir, candidaturas sem atualização e vagas novas por fonte (com nota mínima). Configuração por etapa, por tipo e por fonte (ligado, pop-up, sistema, som), horário de silêncio no fuso da conta, adiar e marcar como lido, sem repetir aviso |
| Tokens de acesso | Tokens pessoais para integrações (servidor MCP, plugin do Congo): mostrados uma única vez, guardados só como hash, com validade de 1 a 365 dias, no máximo 10 ativos e revogação na hora. Um token não cria nem revoga outros tokens |
| Acessibilidade | Central de acessibilidade (botão ♿ arrastável ou Alt+A) com os temas do Congo Grey Parrot (claro, escuro, alto contraste, Kuro, PinkVoid, RedVoid, YellowVoid), os filtros de cor do Congo (inverter, inversão inteligente, protanopia, deuteranopia, tritanopia e monocromia, com as matrizes do Daltonizer do Android) e os recursos do a11y-widget: tamanho do texto de 80% a 140%, fonte para dislexia hospedada no próprio painel, altura de linha, espaçamento, destacar links e títulos, pausar animações e vídeos, cursor grande, foco de teclado, guia de leitura, leitura em voz alta, ocultar imagens, contraste e saturação. Link para pular a navegação e respeito a "reduzir movimento" do sistema As preferências ficam salvas na conta e voltam depois do login em outro navegador. |
| Servidor MCP | Servidor MCP (stdio) para uma IA (Claude, Cursor e outros) usar o Job Dragon: resumo, pendências, avisos, perfis, vagas, compatibilidade, candidaturas e fontes vigiadas, em 30 ferramentas. Sem exclusão de dados; mudanças de etapa entram como agente e, com confiança baixa, viram sugestão para você confirmar. Só fala com a API local (ou HTTPS liberado), com token pessoal que nunca aparece nas respostas |
| Congo Grey Parrot | Plugin para o bot de Discord do [Congo Grey Parrot](https://github.com/thaynabds/CongoGreyParrot): avisos do Job Dragon por mensagem direta, mesmo com o painel fechado, e `/jobdragon resumo`, `/jobdragon avisos` e `/jobdragon pendencias`, usados só na conversa privada com o bot e respondidos só para você. Instalação com `scripts/conectar-congo.sh`; depois `/funcoes ativar jobdragon` no Discord. Tudo gratuito |
| Painel web | Visão geral, central de pendências com ação direta, Kanban com filtros, detalhe com histórico, perfis, fontes e vagas, em português, inglês e espanhol, com o idioma do navegador detectado no primeiro acesso. Idiomas novos são criados automaticamente por `scripts/novo-idioma.mjs` |
| Operação | Um comando sobe banco, API e painel, só em 127.0.0.1. Testes de fumaça e de coleta real. CI no GitHub Actions |

### Planejado

| Próximo | Descrição |
|---|---|
| Gmail e Outlook direto | OAuth com escopos mínimos e sem apagar e-mails. É gratuito, mas cada pessoa precisa criar o próprio app no Google ou na Microsoft. Enquanto isso, a sua IA conectada ao seu e-mail registra as respostas como evidência pelo MCP, sem custo |

Agentes de IA (perguntas, revisão, currículo, carta, entrevista), extensão do navegador e documentos já estão prontos: veja a tabela acima.

A situação de cada requisito está em [docs/requisitos.md](docs/requisitos.md) e a ordem das próximas entregas em [docs/roadmap.md](docs/roadmap.md).

## Documentação

| Documento | Conteúdo |
|---|---|
| [Termo de abertura](docs/project-charter.md) | Justificativa, visão, objetivos SMART, escopo, stakeholders e público-alvo |
| [Requisitos](docs/requisitos.md) | RFs e RNFs numerados e rastreáveis, e regras de negócio |
| [Casos de uso](docs/casos-de-uso.md) | Atores e fluxos principal, alternativos e de exceção |
| [Histórias de usuário](docs/user-stories.md) | Histórias com critérios de aceite em Gherkin |
| [Diagramas](docs/diagramas.md) | C4 (contexto, contêineres e componentes), classes, DER e máquina de estados |
| [Arquitetura](docs/arquitetura.md) | Decisões (ADRs) e justificativas |
| [Modelo de dados](docs/modelo-dados.md) | Tabelas, deduplicação, estados e retenção |
| [API](docs/api.md) | Referência da API REST v1 |
| [Segurança](docs/seguranca.md) | Modelo de ameaça, controles e testes |
| [Integrações](docs/integracoes.md) | O que cada plataforma permite e como |
| [Roadmap](docs/roadmap.md) | Situação e próximas entregas |
| [Governança](docs/governanca.md) | Repositório principal × espelho público e como auditar o processo |
| [Histórico de issues e PRs](docs/historico-issues-prs.md) | Todas as issues e PRs do repositório principal, com a issue que cada PR fecha |
| [Índice da documentação](docs/README.md) | Todos os documentos e a regra de sincronização documentação × código |

Também: [CHANGELOG](CHANGELOG.md) (mudanças por versão), [CONTRIBUTING](CONTRIBUTING.md) (como contribuir), [SECURITY](SECURITY.md) (como relatar falha) e [LICENSE](LICENSE).

## Idiomas

O painel vem em português, inglês e espanhol. No primeiro acesso, o idioma segue a ordem configurada no navegador, e a escolha fica salva. Para criar outro idioma automaticamente:

```bash
node scripts/novo-idioma.mjs fr --nome "Français" --tradutor http://127.0.0.1:5000
```

O tradutor é qualquer serviço compatível com o LibreTranslate. O padrão é um LibreTranslate rodando no próprio computador, então os textos não saem da máquina. Um endereço remoto só é aceito com HTTPS. Os marcadores `{x}` ficam protegidos: se a tradução estragar algum, a frase fica em português e aparece na lista de revisão. Sem tradutor, `--sem-traduzir` copia o português para revisão humana.

## Arquitetura e estrutura

Monólito modular em Java 21 + Spring Boot 4.1 (PostgreSQL, Flyway) e painel em React 19 + TypeScript + Vite 7. Os módulos são separados por responsabilidade e podem virar serviços próprios quando houver motivo ([ADRs](docs/arquitetura.md)).

```
JobDragon/
├── docs/                 documentação (charter, requisitos, casos de uso, histórias, diagramas...)
├── src/
│   ├── jobdragon-api/       API REST (Spring Boot): identity, profiles, jobs, matching, applications, sources, dashboard
│   └── jobdragon-web/       painel web (React + TypeScript)
├── scripts/              configuração, execução, testes de fumaça e verificadores
├── .github/workflows/    integração contínua
├── AGENTS.md             regras para agentes de código (OpenCode)
└── opencode.json         configuração restritiva do OpenCode
```

## Fluxo de branches (Git Flow)

| Branch | Para quê | Recebe de | Regra |
|---|---|---|---|
| `main` | Produção: só versões estáveis com tag | `develop`, por PR de release | Nunca recebe commit direto. Cada release ganha uma tag anotada SemVer (`v0.1.0`, `v0.2.0`, `v0.3.0`) |
| `develop` | Integração do que está pronto | `feature/*` e `fix/*`, por PR | Todo PR referencia a issue com `Closes #N` |
| `feature/issue-NN-descricao` | Uma issue de funcionalidade, documentação ou ferramenta | sai da `develop` | Commits atômicos em Conventional Commits: `feat(sources): ... (#9)` |
| `fix/issue-NN-descricao` | Correção de um defeito registrado em issue | sai da `develop` | `fix(escopo): ... (#31)` |

```mermaid
gitGraph
    commit id: "v0.1.0" tag: "v0.1.0"
    branch develop
    checkout develop
    branch feature/issue-09-fontes-em-lote
    commit id: "feat(sources) #9"
    checkout develop
    merge feature/issue-09-fontes-em-lote
    branch fix/issue-31-coleta-concorrente
    commit id: "fix(sources) #31"
    checkout develop
    merge fix/issue-31-coleta-concorrente
    checkout main
    merge develop tag: "v0.2.0"
```

As issues e os PRs ficam no repositório principal, que é privado; o espelho público recebe o mesmo código e as mesmas tags. O histórico completo de issues e PRs está em [docs/historico-issues-prs.md](docs/historico-issues-prs.md) e o motivo dos dois repositórios em [docs/governanca.md](docs/governanca.md). O passo a passo para contribuir está no [CONTRIBUTING](CONTRIBUTING.md).

## Qualidade e segurança

- **519 testes automatizados**: 315 na API (unitários e de integração com a aplicação completa), 151 no painel, 28 no servidor MCP, 12 no plugin do Congo e 13 na extensão do navegador. Mais um teste ponta a ponta no navegador (Playwright) no CI e verificações contra o sistema rodando de verdade: 26 do teste de fumaça, 24 dos avisos, 15 de uma IA usando o Job Dragon pelo MCP, 29 da instalação e a coleta real.
- **Cobertura:** o build falha abaixo de 80% de linhas nos módulos críticos. Hoje a cobertura geral da API é de 91,9% (linhas). O p95 das leituras principais é de no máximo 103 ms (meta de 300 ms).
- **CI em cada push e PR:** testes das cinco partes, lint do painel, checagem das mensagens de commit e análise de dependências. O total de testes de cada execução aparece no resumo do CI, e os relatórios de teste e cobertura ficam como artefato por 30 dias.
- **Segurança** ([detalhes](docs/seguranca.md)):
  - isolamento por usuário (recurso alheio responde 404);
  - Argon2id e refresh token rotativo com detecção de reuso;
  - proteção contra CSRF, XSS, SQL injection e SSRF;
  - limite de tentativas e de tamanho de requisição;
  - CSP no painel;
  - serviços só em 127.0.0.1;
  - segredos fora do Git;
  - tokens de acesso pessoal guardados só como hash, que não criam outros tokens e são revogados na hora;
  - servidor MCP sem ferramenta de exclusão, com argumentos validados e respostas marcadas como dados não confiáveis;
  - auditoria automática de vazamento (segredos, dados pessoais, metadados e logs);
  - 0 vulnerabilidades conhecidas nas dependências da API (com as transitivas), do painel e do MCP (`npm audit` e OSV-Scanner no CI).

## Licença

Todos os direitos reservados. O código é público só para leitura: instalar, executar, copiar, modificar, usar comercialmente, hospedar ou usar para treinar IA não é permitido sem autorização por escrito da autora. Para ver o sistema funcionando, use a versão hospedada oficial. Texto completo em [LICENSE](LICENSE).
