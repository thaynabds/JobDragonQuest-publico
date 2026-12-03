// Testes do contador de testes dos READMEs (node --test scripts/verificar/contar-testes.test.mjs).
import assert from "node:assert/strict";
import { readFileSync, readdirSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";

import { aplicar, contar } from "./contar-testes.mjs";

const REGRA_PT = {
  arquivo: "README.md",
  badge: [/testes-\d+%20passando/, (c) => `testes-${c.total}%20passando`],
  frase: [
    /\*\*\d+ testes automatizados\*\*: \d+ na API \(([^)]*)\), \d+ no painel/,
    (c, m) => `**${c.total} testes automatizados**: ${c.api} na API (${m[1]}), ${c.painel} no painel`,
  ],
};

test("o total é a soma das partes e toda parte tem teste", () => {
  const c = contar();
  assert.equal(c.total, c.api + c.painel + c.mcp + c.congo + c.extensao);
  for (const parte of ["api", "painel", "mcp", "congo", "extensao"]) assert.ok(c[parte] > 0, `${parte} sem testes`);
});

test("não conta os testes da pasta comercial (o espelho público tem o mesmo número)", () => {
  const pasta = "src/jobdragon-api/src/test/java/dev/jobdragon/comercial";
  const contarEm = (dir) =>
    readdirSync(dir, { withFileTypes: true }).reduce(
      (s, e) => s + (e.isDirectory() ? contarEm(join(dir, e.name)) : (readFileSync(join(dir, e.name), "utf8").match(/^\s*@(Test|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)\b/gm) ?? []).length),
      0,
    );
  const comerciais = contarEm(pasta);
  assert.ok(comerciais > 0, "controle: a pasta comercial tem testes");
  const todos = contarEm("src/jobdragon-api/src/test");
  assert.equal(contar().api, todos - comerciais, "a contagem da API é tudo menos os comerciais");
});

test("troca o badge e a frase, mantendo o texto entre parênteses", () => {
  const texto = "x ![T](https://img.shields.io/badge/testes-1%20passando-16a34a) y\n- **1 testes automatizados**: 1 na API (unitários e integração), 0 no painel, z";
  const novo = aplicar(texto, REGRA_PT, { total: 9, api: 5, painel: 4 });
  assert.match(novo, /testes-9%20passando/);
  assert.match(novo, /\*\*9 testes automatizados\*\*: 5 na API \(unitários e integração\), 4 no painel, z/);
});

test("falha alto se o README perdeu o trecho do contador", () => {
  assert.throws(() => aplicar("sem contador", REGRA_PT, { total: 1, api: 1, painel: 0 }), /não achei o trecho/);
});
