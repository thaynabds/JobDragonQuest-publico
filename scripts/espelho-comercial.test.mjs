// Testes do filtro do código comercial no espelho público (node --test).
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, test } from "node:test";

import { arvoreFiltrada, COMERCIAL, dependenciasDoNucleo, ehComercial } from "./espelho-comercial.mjs";

const repos = [];
after(() => repos.forEach((dir) => rmSync(dir, { recursive: true, force: true })));

function git(cwd, ...args) {
  const result = spawnSync("git", args, { cwd, encoding: "utf8" });
  assert.equal(result.status, 0, result.stderr);
  return result.stdout.trim();
}

/** Repositório descartável com os arquivos dados, já commitados. */
function repo(arquivos) {
  const dir = mkdtempSync(join(tmpdir(), "espelho-teste-"));
  repos.push(dir);
  git(dir, "init", "-q", "-b", "main");
  for (const [caminho, conteudo] of Object.entries(arquivos)) {
    mkdirSync(join(dir, dirname(caminho)), { recursive: true });
    writeFileSync(join(dir, caminho), conteudo);
  }
  git(dir, "add", "-A");
  git(dir, "-c", "user.name=Teste", "-c", "user.email=teste@example.invalid", "commit", "-q", "-m", "inicial");
  return dir;
}

const JAVA = "src/jobdragonquest-api/src/main/java/dev/jobdragonquest/";

test("a árvore filtrada não tem nenhum arquivo comercial e mantém o núcleo", () => {
  const arquivos = { [`${JAVA}identity/Role.java`]: "enum Role {}\n", "README.md": "# Projeto\n" };
  for (const pasta of COMERCIAL) arquivos[`${pasta}sub/Arquivo.txt`] = "segredo comercial\n";
  const dir = repo(arquivos);

  const tree = arvoreFiltrada("HEAD", { cwd: dir });
  const nomes = git(dir, "ls-tree", "-r", "--name-only", tree).split("\n");
  assert.deepEqual(nomes.sort(), ["README.md", `${JAVA}identity/Role.java`].sort());
  assert.equal(git(dir, "status", "--porcelain"), "", "o filtro não pode mexer no índice nem nos arquivos");
});

test("sem código comercial, a árvore filtrada é igual à original", () => {
  const dir = repo({ "README.md": "# Projeto\n", [`${JAVA}App.java`]: "class App {}\n" });
  assert.equal(arvoreFiltrada("HEAD", { cwd: dir }), git(dir, "rev-parse", "HEAD^{tree}"));
});

test("pastas com nome parecido não são confundidas com as comerciais", () => {
  assert.equal(ehComercial(`${JAVA}comercial/Plano.java`), true);
  assert.equal(ehComercial(`${JAVA}comercialização/Plano.java`), false);
  assert.equal(ehComercial("docs/comercial-publico.md"), false);
  assert.equal(ehComercial("src/jobdragonquest-web/src/comercial/admin/Painel.tsx"), true);
});

test("acusa o núcleo que importa o código comercial, em Java e em TypeScript", () => {
  const dir = repo({
    [`${JAVA}identity/AuthService.java`]: "package dev.jobdragonquest.identity;\nimport dev.jobdragonquest.comercial.Planos;\n",
    "src/jobdragonquest-web/src/App.tsx": 'import { Painel } from "./comercial/admin/Painel";\n',
    "src/jobdragonquest-web/src/rotas.ts": 'const pagina = await import("./comercial/admin");\n',
    "src/jobdragonquest-mcp/src/index.ts": 'const x = require("../comercial");\n',
  });
  assert.deepEqual(dependenciasDoNucleo({ cwd: dir }).sort(), [
    `${JAVA}identity/AuthService.java:2`,
    "src/jobdragonquest-mcp/src/index.ts:1",
    "src/jobdragonquest-web/src/App.tsx:1",
    "src/jobdragonquest-web/src/rotas.ts:1",
  ]);
});

test("aceita as ligações que continuam funcionando sem a pasta comercial", () => {
  const dir = repo({
    [`${JAVA}comercial/Planos.java`]: "package dev.jobdragonquest.comercial;\nimport dev.jobdragonquest.identity.Role;\n",
    "src/jobdragonquest-api/src/main/resources/application.yml": "flyway:\n  locations: classpath:db/migration,classpath:db/migration-comercial\n",
    "src/jobdragonquest-web/src/App.tsx": 'const extras = import.meta.glob("./comercial/*/index.tsx");\nimport { x } from "./comercialização";\n',
    "docs/arquitetura.md": "O pacote dev.jobdragonquest.comercial fica só no privado.\n",
  });
  assert.deepEqual(dependenciasDoNucleo({ cwd: dir }), []);
});
