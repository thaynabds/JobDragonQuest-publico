// Testes das variáveis que o conectar-mcp grava para o servidor MCP (node --test scripts/conectar-mcp.test.mjs).
import assert from "node:assert/strict";
import { test } from "node:test";

import { mcpEnv, parseArgs } from "./conectar-mcp.mjs";

const TOKEN = "/home/teste/.config/jobdragon/mcp-token";

test("API HTTPS escolhida pela pessoa liga a permissão de endereço remoto", () => {
  const env = mcpEnv({ api: "https://jobdragon.works", tokenFile: TOKEN });
  assert.deepEqual(env, { JOBDRAGON_TOKEN_FILE: TOKEN, JOBDRAGON_API_URL: "https://jobdragon.works", JOBDRAGON_ALLOW_REMOTE: "1" });
});

test("API local não liga a permissão de endereço remoto", () => {
  for (const api of ["http://127.0.0.1:8080", "http://localhost:8080"]) {
    const env = mcpEnv({ api, tokenFile: TOKEN });
    assert.equal(env.JOBDRAGON_ALLOW_REMOTE, undefined, api);
    assert.equal(env.JOBDRAGON_API_URL, api);
  }
});

test("o token nunca vai para as variáveis, só o caminho do arquivo", () => {
  const env = mcpEnv({ api: "https://jobdragon.works", tokenFile: TOKEN });
  assert.ok(!Object.values(env).some((v) => String(v).startsWith("jdq_")));
  assert.equal(env.JOBDRAGON_TOKEN, undefined);
});

test("--servidor aponta para uma cópia do MCP; sem ele, usa a do repositório", () => {
  const padrao = parseArgs(["--cliente", "json"]);
  assert.ok(padrao.server.endsWith("src/jobdragon-mcp/dist/index.js"));
  const outro = parseArgs(["--cliente", "json", "--servidor", "/opt/jobdragon-mcp/dist/index.js"]);
  assert.equal(outro.server, "/opt/jobdragon-mcp/dist/index.js");
});
