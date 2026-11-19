# Changelog

Todas as mudanças relevantes do JobDragonQuest. O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/)
e as versões seguem o [SemVer 2.0.0](https://semver.org/lang/pt-BR/). Os números entre parênteses são as issues do
repositório principal; a lista completa está em [docs/historico-issues-prs.md](docs/historico-issues-prs.md).

## [Não lançado]

### Adicionado
- Meus dados: cota de arquivos por conta (25 MB por padrão, configurável) com barra de uso em Configurações; "Baixar todos os meus dados" gera um ZIP com cada tabela da pessoa em JSON e os arquivos originais, com a senha e uma vez por dia, também com a conta suspensa; sem hash de senha, sessões, códigos de recuperação ou hash de tokens (#265).
- Apagar a conta agora dá 7 dias para desistir: a conta para na hora (sessões e tokens revogados), entrar de novo dentro do prazo cancela e avisa, e depois do prazo tudo é apagado de vez (#265).
- Auditoria encadeada por hash: cada registro guarda o hash do anterior e um verificador aponta o primeiro registro alterado ou apagado. No PostgreSQL, um gatilho recusa UPDATE, DELETE e TRUNCATE na auditoria (#265).
- Contas: papéis Usuário, Suporte, Admin e Acesso Total, e suspensão ou banimento com motivo que vale na hora. A conta suspensa fica em modo restrito (vê a própria conta, os avisos, pode apagar a conta e falar com a equipe) e os tokens pessoais param. A última conta de Acesso Total não pode ser apagada (#263).
- Painel web: a tela de entrada ganhou o endereço próprio `/entrar` (com `?modo=cadastro` para abrir direto no cadastro). A versão hospedada mostra uma página de apresentação para quem ainda não entrou; a versão pública continua abrindo direto na tela de entrada (#260).

### Alterado
- Licença: proibições explícitas (cópia, modificação, instalação, execução, hospedagem como serviço, uso comercial e treino de IA), sem exceção. Os READMEs passam a ser só leitura e apontam para a versão hospedada oficial; as instruções de instalação, o prompt para IA e o guia de deploy ficam só no repositório principal, em `docs/comercial/` (#261).
- Espelho público: o código comercial da versão hospedada (pastas listadas em `scripts/espelho-comercial.mjs`) fica só no repositório principal. O espelho recebe e audita a árvore sem ele, e o CI garante que o núcleo não depende desse código (#258).

## [0.9.1] - 2026-11-14

### Adicionado
- Painel web: em Configurações, a seção Envio automático mostra o aprendizado (10 envios confirmados com um clique) e liga ou desliga o envio automático da extensão. Ligar exige o aviso aceito; desligar é sempre permitido. O servidor continua conferindo tudo (#246).

## [0.9.0] - 2026-11-12

### Adicionado
- Envio automático pela extensão, ligado pela pessoa só depois de 10 envios com um clique confirmados (a IA aprende a preencher). Antes de ligar, aviso obrigatório. O servidor confere a liga e o aprendizado, não só a tela (`/api/v1/assist/envio-automatico`) (#246).

## [0.8.4] - 2026-11-12

### Adicionado
- Envio com um clique a partir do JobDragonQuest: a extensão preenche a candidatura, confere os campos e envia só depois da confirmação da pessoa. Para com CAPTCHA ou campo sensível vazio. O envio é registrado na candidatura com data, hora e o endereço para conferir (`POST /api/v1/assist/submitted`) (#242).

## [0.8.3] - 2026-11-12

### Corrigido
- Os testes da extensão usavam um número de telefone no formato brasileiro, que reprovava a auditoria de vazamento do espelho público; agora usam um número fictício (#238).

## [0.8.2] - 2026-11-11

### Adicionado
- Preenchimento da candidatura pela extensão a partir da vaga salva: a API devolve as respostas do perfil que mais combina com a vaga (`POST /api/v1/assist/prefill`), e a extensão preenche só campos de texto vazios. Nunca envia o formulário e nunca preenche CPF, deficiência, raça, gênero, orientação ou consentimentos (#234).

### Corrigido
- A extensão usava o primeiro perfil da conta e o nome do perfil como nome da pessoa; agora usa o perfil recomendado para a vaga e o nome social do contato (#234).

## [0.8.1] - 2026-11-10

### Corrigido
- O menu lateral rola em telas baixas: idioma e "Sair" voltam a ser alcançáveis (#214).
- As colunas do quadro de candidaturas quebram em linhas em vez de passar da borda da tela; coluna com muitos cartões rola por dentro (#214).
- O link "Pular para o conteúdo" fica escondido até receber foco do teclado (#214).

## [0.8.0] - 2026-11-10

### Adicionado
- A visão geral mostra "O que você pode fazer aqui", com atalho para cada função do painel: vagas, candidaturas, fontes, perfil e currículo, preparar candidatura, chat com a IA, mercado, triagem, concursos e revisão (#223).
- Atalho **JobDragonQuest** no menu de aplicativos (Linux) ou em Aplicativos (macOS), criado por `scripts/instalar-atalho.sh`: liga o que estiver desligado e abre o painel no navegador, sem terminal (#222).
- Chat com a IA dentro do painel, em Assistentes: a pessoa escolhe Ollama no próprio computador (gratuito), Anthropic ou OpenAI com a chave dela, e a IA usa as mesmas ferramentas do servidor MCP. Toda alteração pede permissão antes; a chave vai direto do navegador ao provedor e o JobDragonQuest não a recebe (#221).

## [0.7.3] - 2026-11-10

### Corrigido
- Com um tema do widget de acessibilidade ligado, cartões, tabelas, barra superior e campos voltam a usar a cor de superfície do tema, e o texto continua legível (#220).

### Adicionado
- Cartões da visão geral clicáveis, levando à tela certa, com explicação em português, inglês e espanhol (#221).
- Avisos com endereço para agir e texto completo; o painel conta avaliações comportamentais pendentes como testes (#221).

### Alterado
- O assistente de e-mail pelo MCP extrai empresa, cargo, link, plataforma, etapa, próxima ação e prazo de cada e-mail, lê o link da vaga para confirmar os dados e registra no JobDragonQuest (#221).

### Corrigido
- Colunas do quadro de candidaturas dividem a largura da tela; a coluna Reprovada não fica mais cortada (#214).
- Com um tema do widget de acessibilidade ligado, cartões, tabelas, barra superior e campos voltam a usar a cor de superfície do tema, e o texto continua legível (#220).
- Dicas do i, alertas e avisos mantêm fundo sólido com um tema do widget de acessibilidade (#216).

## [0.7.2] - 2026-11-10

### Alterado
- Painel de avisos com a mesma transparência do menu lateral (#210).

### Corrigido
- Pergunta de experiência não mostra mais o prefixo "Mencionado na descrição" (#208).
- Os links "Esqueceu sua senha?" e "Não tem conta?" voltam a parecer links, também com tema do widget ligado (#210).

## [0.7.1] - 2026-11-09

### Corrigido
- A análise de perguntas da vaga ia sem o perfil e dava erro interno; parâmetro obrigatório ausente agora responde 400 (#205).

### Alterado
- Menu lateral 90% opaco com leve desfoque: o conteúdo atrás aparece sem atrapalhar a leitura (#202).

## [0.7.0] - 2026-11-09

### Adicionado
- Currículo com escolha por dado, prévia em tempo real e download em Word; vários links e campo aberto de diversidade (#190).
- Busca e filtros equivalentes em português, inglês e espanhol, com nível deduzido do título (#190).
- Assistentes de carreira executados pela IA ligada por MCP, sem custo (#192).
- Assistente que acompanha e-mails de candidatura pelo conector da própria IA, só leitura (#198).
- Acompanhamento de concursos, com leitura de páginas e PDFs oficiais (#192).
- Base de perguntas de triagem, central de ajuda, exportação CSV, exclusão de conta, filtro por idioma da vaga e preenchimento de formulário pela extensão (#192).
- Francês, italiano, chinês, japonês, hindi, árabe, bengali, russo e indonésio nas telas principais; o restante aparece em inglês (#192).

### Alterado
- O painel de acessibilidade próprio deu lugar ao AccessAbility Widget 2.3.0; as preferências ficam neste navegador (#196).

### Corrigido
- O painel de avisos não alarga mais a tela (#194).
- Método HTTP não aceito responde 405 em vez de 500 (#190).

## [0.6.2] - 2026-11-09

### Adicionado
- Laudo, diploma e histórico escolar como documentos do perfil. O laudo não tem o texto extraído e não abre por token de integração (#187).
- O login avisa quantas tentativas restam e só bloqueia depois de 5 erros (#186).

### Corrigido
- Responsividade de todas as telas, de 320 px a telas largas, com teste automático em 5 larguras (#184).
- Abrir várias páginas em seguida deslogava a pessoa (#184).
- O aviso de versão não pede mais para recarregar quando o painel já é o mais novo (#184).

## [0.6.1] - 2026-11-09

### Adicionado
- Extensão do navegador aceita servidor em HTTPS, com permissão pedida na hora (#180).

### Alterado
- Espelho público publicado por commit limpo, sem o histórico do principal (#180).

### Corrigido
- `render.yaml` sem e-mail e sem endereço do banco (#178).

## [0.6.0] - 2026-11-09

### Adicionado
- Conta: ver senha, permanecer conectado, alterar nome, e-mail e senha, e códigos de recuperação para quem esquecer a senha (#172).
- Perfil: níveis aceitos, fusos, idiomas, raio, telefones, nacionalidades, faixa salarial, nome social, diversidade, horários de contato, competências comportamentais, links extras e escolha do que aparece no currículo (#172).
- Currículo e carta no idioma da vaga, com tradução automática opcional e textos editáveis (#172).
- Tokens de acesso sem validade, frequência das fontes em horas ou dias, identificador do board com qualquer caractere (#172).
- Excluir um aviso ou todos, aviso de nova versão dentro do painel e menu recolhido que abre de qualquer página (#172).
- Leitura de currículo em itens separados e de arquivos ODT, ODS, Excel (.xlsx), CSV e Markdown, com os formatos informados na tela (#172, #174).
- Botão "i" com explicação nos campos e conversor de moedas de países de língua portuguesa, inglesa e espanhola (#174).

### Corrigido
- Word gerado por outros programas (prefixo diferente no XML) virava uma linha só, e PDF com colunas saía embaralhado (#172).
- A busca do LinkedIn salva como fonte perdia as palavras-chave, e os filtros de outros sites eram cortados (#172).

### Adicionado
- Aviso de commit grande (mais de 30 arquivos ou 800 linhas) no hook de pre-commit e nos PRs do CI, sem bloquear (#170).

## [0.5.1] - 2026-11-07

### Adicionado
- Teste ponta a ponta no navegador (Playwright): conta, perfil, candidatura, etapa com evidência e isolamento de outra
  conta, contra a API e um PostgreSQL limpos no CI (#166).
- `docs/adr/`: um arquivo por decisão de arquitetura (ADR-001 a ADR-010) (#166).

### Corrigido
- ADRs citavam react-i18next, fila com `SKIP LOCKED`, escopos de token e `traceId`, que não existem no código (#166).

## [0.5.0] - 2026-11-07

### Adicionado
- Ruff (Python) e Checkstyle (Java) no CI, hooks de pre-commit e commit-msg (`scripts/instalar-hooks.sh`) (#159).
- `X-Request-Id` em cada requisição e no log, com opção de log em JSON (#159).
- Teste ponta a ponta do fluxo coleta → análise → candidatura e medição do p95 (pior rota 103 ms, limite 300 ms) (#159).
- Página de Release criada pelo CI a partir do CHANGELOG (#159).
- `docs/runbook.md` e `docs/acessibilidade.md` (#159).

## [0.4.2] - 2026-11-07

### Alterado
- pdfbox 3.0.8 (leitura de PDF dos documentos do perfil) e SDK do MCP 1.32.2 (#150).
- Ações do CI atualizadas (checkout 7, setup-java 6, setup-node 7, setup-python 7) e fixadas por SHA (#150).
- Dependabot ignora versões major de bibliotecas, que exigem migração planejada (#151), e agrupa as menores (#150).

### Corrigido
- PRs do Dependabot deixavam vermelha a página de Actions do espelho público, onde não podem ser mergeados: o CI de
  pull_request passa a rodar só no repositório principal (#150).

## [0.4.1] - 2026-11-07

### Adicionado
- `LICENSE`, `CHANGELOG.md`, `CONTRIBUTING.md` e `SECURITY.md` (#130).
- Templates de issue (bug, funcionalidade, documentação) e de PR com checklist de testes e segurança (#130).
- Dependabot semanal para Maven, npm (painel e MCP) e GitHub Actions (#130).
- `docs/README.md` com o índice dos documentos e a regra de sincronização documentação × código (#130).
- `docs/governanca.md` explicando o espelho público e `docs/historico-issues-prs.md` com o histórico exportado (#130).
- Coluna de issue na rastreabilidade de `docs/requisitos.md` (RF → issue → teste) (#130).
- Conjunto padrão de 23 labels nos dois repositórios (#130).

- CI publica os relatórios de teste e cobertura como artefato e o total de testes no resumo de cada execução (#131).
- Análise de dependências com OSV-Scanner no SBOM CycloneDX da API (com as transitivas), no painel e no MCP (#131).
- Checagem de Conventional Commits em cada PR (`scripts/verificar/commits.mjs`, com testes) (#131).
- ESLint no painel, dentro do `npm run verify`, com regras contra `eval` e injeção de HTML (#131).
- Formato de erro da API documentado em `docs/api.md` e coberto pelo `ErrorFormatTest` (#131).

### Corrigido
- Notificação do sistema podia mostrar empresa e cargo antes de carregar a preferência "esconder detalhes"; o teste
  que cobria isso era instável e agora reproduz a corrida de forma determinística (#131).
- minimatch 10.2.6 (GHSA-g3hv-75wg-m249, negação de serviço), trazida pelo ESLint, fixada em 11.0.1 (#131).
- Teste do editor de perfil falhava com a máquina carregada: a espera depois de salvar tinha só 1 s (#131).
- 401 da segurança saía sem corpo e 413 do limite de tamanho saía fora do formato Problem Details (#131).
- Verificador de Git Flow recusava commits com várias issues e branches com número de três dígitos (#131).
- RF22, RF23 e RF25 constavam como planejados embora entregues na v0.4.0 (#130).
- Roadmap com critérios e cenários desatualizados depois da v0.4.0 (#130).

## [0.4.0] - 2026-11-07

### Adicionado
- Perfil completo: 13 senioridades, competências em anos, meses e dias, idiomas por nome (#96).
- Filtros do perfil valem na coleta e na compatibilidade (#102).
- Ações em lote no quadro de candidaturas (#106) e contatos de recrutadores e gestores (#108).
- Vagas favoritas e busca por vagas parecidas (#110).
- Modo de automação por perfil com fila de revisão (#112).
- Vaga a partir do link e importação de candidaturas por CSV (#114).
- Análise de perguntas e revisão da candidatura antes de enviar (#115).
- Extensão gratuita do navegador para salvar a vaga da página aberta (#116).
- Currículo e carta ajustados à vaga e ferramentas de carreira (#118).
- Documentos do perfil e atualização do currículo por PDF, Word, link e foto (#124).
- Preferências de acessibilidade salvas na conta (#126).

### Corrigido
- Testes do agendador de coleta dependiam da ordem de execução e falhavam no CI (#98). Era a causa do CI vermelho na
  `main` do espelho até a v0.3.2, que saiu da `main` antiga sem essa correção.

## [0.3.2] - 2026-11-07

### Corrigido
- Conexão do MCP com o Claude Code (ordem do `-e` no registro) e token colado com marcadores de colagem (#119).

## [0.3.1] - 2026-11-07

### Adicionado
- Espelho público com histórico limpo e script que audita antes de publicar (#89).

### Corrigido
- PostgreSQL local sobe mesmo depois de mover a pasta do projeto (#87).

## [0.3.0] - 2026-11-07

### Adicionado
- Avisos configuráveis com pop-up, notificação do sistema, som e sino (#55, #56).
- Tokens de acesso pessoal para integrações (#57).
- Servidor MCP (#58) e instalação em um comando com conexão do MCP (#59).
- README com prompt pronto para IA (#54) e nova logo (#61).
- Painel em português, inglês e espanhol com idiomas automatizados (#63).
- Central de acessibilidade (#64) e plugin do Congo Grey Parrot para o Discord (#65, #92, #94).

### Alterado
- O projeto passa a se chamar JobDragonQuest (#83).

## [0.2.1] - 2026-11-06

### Corrigido
- Regra de crédito do AGENTS.md disparava a própria checagem (#50).

## [0.2.0] - 2026-11-06

### Adicionado
- Fontes vigiadas em lote para vários perfis (#9), coleta de ATS públicos com agendador (#10) e lembretes de fontes
  assistidas (#11).
- Painel web completo em português e inglês (#12 a #17).
- Documentação de engenharia: charter, requisitos, casos de uso, histórias e diagramas (#1 a #5), estrutura `src/` (#6),
  README (#7) e CI (#8).
- unlazy e OpenCode no projeto (#18) e testes de fumaça e de coleta real (#19).

### Corrigido
- Coleta manual concorrente com o agendador (#31), casos de borda da compatibilidade (#32), parada dos serviços (#36)
  e acabamento do painel (#38).

## [0.1.0] - 2026-11-05

### Adicionado
- Núcleo da API: contas, perfis, vagas, compatibilidade, candidaturas de qualquer origem, Kanban, pendências e auditoria,
  rodando no PostgreSQL local.

[Não lançado]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.6.2...develop
[0.6.2]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.6.1...v0.6.2
[0.6.1]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.6.0...v0.6.1
[0.6.0]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.5.1...v0.6.0
[0.5.1]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.5.0...v0.5.1
[0.5.0]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.4.2...v0.5.0
[0.4.2]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.4.1...v0.4.2
[0.4.1]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.4.0...v0.4.1
[0.4.0]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.3.2...v0.4.0
[0.3.2]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.3.1...v0.3.2
[0.3.1]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.3.0...v0.3.1
[0.3.0]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.2.1...v0.3.0
[0.2.1]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.2.0...v0.2.1
[0.2.0]: https://github.com/thaynabds/JobDragonQuest-publico/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/thaynabds/JobDragonQuest-publico/releases/tag/v0.1.0
