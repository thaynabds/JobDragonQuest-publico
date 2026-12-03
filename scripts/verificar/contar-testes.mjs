// Conta os testes automatizados de cada parte do Job Dragon e mantém o contador dos READMEs em dia.
//
//   node scripts/verificar/contar-testes.mjs              mostra a contagem
//   node scripts/verificar/contar-testes.mjs --atualizar  grava o contador nos READMEs (pt, en, es)
//   node scripts/verificar/contar-testes.mjs --verificar  falha se algum README estiver com número velho (roda no CI)
//
// Conta os testes declarados no código (@Test do JUnit, it/test do Vitest e do node:test, def test_ do Python), sem as
// pastas comerciais: assim o número é o mesmo no repositório principal e no espelho público. Quem prova que passam é o CI.
import { readdirSync, readFileSync, statSync, writeFileSync } from "node:fs";
import { dirname, join, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";

import { COMERCIAL } from "../espelho-comercial.mjs";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "../..");

const PARTES = [
  { chave: "api", dir: "src/jobdragon-api/src/test", arquivo: /\.java$/, teste: /^\s*@(Test|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)\b/gm },
  { chave: "painel", dir: "src/jobdragon-web/src", arquivo: /\.test\.(ts|tsx|js|mjs)$/, teste: /^\s*(it|test)(\.each\([^\n]*?\))?\(/gm },
  { chave: "mcp", dir: "src/jobdragon-mcp/src", arquivo: /\.test\.(ts|js|mjs)$/, teste: /^\s*(it|test)(\.each\([^\n]*?\))?\(/gm },
  { chave: "congo", dir: "integrations/congo", arquivo: /^test_.*\.py$/, teste: /^\s*(async\s+)?def test_\w*\(/gm },
  { chave: "extensao", dir: "extensao-navegador", arquivo: /\.test\.(js|mjs)$/, teste: /^\s*(it|test)\(/gm },
];

const comercial = (caminho) => COMERCIAL.some((pasta) => (caminho + "/").startsWith(pasta) || caminho.startsWith(pasta));

function arquivos(dir) {
  const fora = [];
  const visitar = (atual) => {
    for (const nome of readdirSync(atual)) {
      if (nome === "node_modules" || nome.startsWith(".") || nome === "target" || nome === "dist") continue;
      const completo = join(atual, nome);
      const rel = relative(ROOT, completo).split("\\").join("/");
      if (comercial(rel)) continue;
      if (statSync(completo).isDirectory()) visitar(completo);
      else fora.push(completo);
    }
  };
  visitar(join(ROOT, dir));
  return fora;
}

export function contar() {
  const porParte = {};
  for (const parte of PARTES) {
    porParte[parte.chave] = arquivos(parte.dir)
      .filter((f) => parte.arquivo.test(f.split("/").pop()))
      .reduce((soma, f) => soma + (readFileSync(f, "utf8").match(parte.teste) ?? []).length, 0);
  }
  const total = Object.values(porParte).reduce((a, b) => a + b, 0);
  return { total, ...porParte };
}

// Cada README: o badge e a frase da seção de qualidade, com as partes na mesma ordem.
const READMES = [
  {
    arquivo: "README.md",
    badge: [/testes-\d+%20passando/, (c) => `testes-${c.total}%20passando`],
    frase: [
      /\*\*\d+ testes automatizados\*\*: \d+ na API \(([^)]*)\), \d+ no painel, \d+ no servidor MCP, \d+ no plugin do Congo e \d+ na extensão do navegador\./,
      (c, m) => `**${c.total} testes automatizados**: ${c.api} na API (${m[1]}), ${c.painel} no painel, ${c.mcp} no servidor MCP, ${c.congo} no plugin do Congo e ${c.extensao} na extensão do navegador.`,
    ],
  },
  {
    arquivo: "README.en.md",
    badge: [/tests-\d+%20passing/, (c) => `tests-${c.total}%20passing`],
    frase: [
      /\*\*\d+ automated tests\*\*: \d+ in the API \(([^)]*)\), \d+ in the dashboard, \d+ in the MCP server, \d+ in the Congo plugin and \d+ in the browser extension\./,
      (c, m) => `**${c.total} automated tests**: ${c.api} in the API (${m[1]}), ${c.painel} in the dashboard, ${c.mcp} in the MCP server, ${c.congo} in the Congo plugin and ${c.extensao} in the browser extension.`,
    ],
  },
  {
    arquivo: "README.es.md",
    badge: [/pruebas-\d+%20aprobadas/, (c) => `pruebas-${c.total}%20aprobadas`],
    frase: [
      /\*\*\d+ pruebas automatizadas\*\*: \d+ en la API \(([^)]*)\), \d+ en el panel, \d+ en el servidor MCP, \d+ en el plugin de Congo y \d+ en la extensión del navegador\./,
      (c, m) => `**${c.total} pruebas automatizadas**: ${c.api} en la API (${m[1]}), ${c.painel} en el panel, ${c.mcp} en el servidor MCP, ${c.congo} en el plugin de Congo y ${c.extensao} en la extensión del navegador.`,
    ],
  },
];

export function aplicar(texto, regra, c) {
  let novo = texto;
  for (const [padrao, troca] of [regra.badge, regra.frase]) {
    const m = novo.match(padrao);
    if (!m) throw new Error(`${regra.arquivo}: não achei o trecho do contador (${padrao.source.slice(0, 40)}…)`);
    novo = novo.replace(padrao, troca(c, m));
  }
  return novo;
}

function principal() {
  const modo = process.argv[2] ?? "";
  const c = contar();
  console.log(`Testes: ${c.total} (API ${c.api}, painel ${c.painel}, MCP ${c.mcp}, Congo ${c.congo}, extensão ${c.extensao})`);
  if (!modo) return;
  const velhos = [];
  for (const regra of READMES) {
    const caminho = join(ROOT, regra.arquivo);
    const atual = readFileSync(caminho, "utf8");
    const novo = aplicar(atual, regra, c);
    if (novo === atual) continue;
    if (modo === "--atualizar") writeFileSync(caminho, novo);
    else velhos.push(regra.arquivo);
  }
  if (modo === "--verificar") {
    if (velhos.length > 0) {
      console.error(`Contador de testes desatualizado em: ${velhos.join(", ")}. Rode: node scripts/verificar/contar-testes.mjs --atualizar`);
      process.exit(1);
    }
    console.log("CONTADOR_DE_TESTES_OK");
  } else if (modo === "--atualizar") {
    console.log("READMEs atualizados.");
  } else {
    console.error(`Opção desconhecida: ${modo}`);
    process.exit(2);
  }
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) principal();
