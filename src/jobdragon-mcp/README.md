# Job Dragon MCP

Servidor MCP (stdio) para uma IA usar o Job Dragon que roda no seu computador. O cliente de IA inicia este programa e conversa com ele sem abrir porta de rede.

## Configuração

1. Suba o Job Dragon (`scripts/iniciar.sh`) e crie um token em **Configurações → Integrações e tokens de acesso** no painel.
2. Compile uma vez: `npm ci && npm run build` nesta pasta.
3. Registre no cliente de IA. O jeito mais fácil é `node scripts/conectar-mcp.mjs` na raiz do projeto, que lê o token sem mostrá-lo. À mão:

```json
{
  "mcpServers": {
    "jobdragon": {
      "command": "node",
      "args": ["/caminho/para/JobDragon/src/jobdragon-mcp/dist/index.js"],
      "env": { "JOBDRAGON_TOKEN_FILE": "/home/voce/.config/jobdragon/mcp-token", "JOBDRAGON_API_URL": "http://127.0.0.1:8080" }
    }
  }
}
```

| Variável | Padrão | Regra |
|---|---|---|
| `JOBDRAGON_TOKEN_FILE` | — | Recomendada. Arquivo com o token (permissão 600): a configuração do cliente guarda só o caminho |
| `JOBDRAGON_TOKEN` | — | Alternativa: o token `jdq_…` direto na variável |
| `JOBDRAGON_API_URL` | `http://127.0.0.1:8080` | Só a própria máquina por HTTP. Servidor remoto exige HTTPS e `JOBDRAGON_ALLOW_REMOTE=1` |

## Ferramentas

`jobdragon_resumo`, `jobdragon_pendencias`, `jobdragon_avisos`, `jobdragon_marcar_aviso_lido`, `jobdragon_listar_perfis`, `jobdragon_listar_vagas`, `jobdragon_ver_vaga`, `jobdragon_compatibilidade`, `jobdragon_cadastrar_vaga`, `jobdragon_listar_candidaturas`, `jobdragon_ver_candidatura`, `jobdragon_registrar_candidatura`, `jobdragon_atualizar_etapa`, `jobdragon_adicionar_nota`, `jobdragon_listar_fontes`, `jobdragon_coletar_fonte`, `jobdragon_cadastrar_fontes` e `jobdragon_ligar_fontes`.

## Segurança

- Nenhuma ferramenta apaga dados, mexe em tokens ou na conta. Um token não consegue criar outros tokens.
- Argumentos validados (ids UUID, URLs http/https, enums fechados, tamanhos máximos) antes de chamar a API; caminhos montados por segmentos codificados.
- Mudança de etapa sempre como fonte `AGENT`: com confiança abaixo do mínimo, vira sugestão que você confirma no painel.
- Respostas marcadas como dados não confiáveis (vagas e e-mails vêm de fora) e limitadas a 60 mil caracteres. O token nunca aparece em resposta nem em erro.
- Revogar o token no painel corta o acesso na hora.

Testes: `npm run verify`. Teste contra a API real: `node scripts/verificar/mcp-real.mjs` na raiz.
