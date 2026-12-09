// Testes do empacotamento da extensão (node --test scripts/extensao/empacotar.test.mjs).
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import { inflateRawSync } from "node:zlib";

import { ARQUIVO_DA_EXTENSAO, ID_FIREFOX, manifestPara, pacote, zip } from "./empacotar.mjs";

const BASE = JSON.parse(readFileSync(new URL("../../extensao-navegador/manifest.json", import.meta.url), "utf8"));

/** Lê um zip pelos cabeçalhos locais: nome → conteúdo. */
function abrir(buffer) {
  const arquivos = new Map();
  let i = 0;
  while (buffer.readUInt32LE(i) === 0x04034b50) {
    const metodo = buffer.readUInt16LE(i + 8);
    const tamanho = buffer.readUInt32LE(i + 18);
    const nomeTam = buffer.readUInt16LE(i + 26);
    const extra = buffer.readUInt16LE(i + 28);
    const nome = buffer.subarray(i + 30, i + 30 + nomeTam).toString("utf8");
    const dados = buffer.subarray(i + 30 + nomeTam + extra, i + 30 + nomeTam + extra + tamanho);
    arquivos.set(nome, metodo === 8 ? inflateRawSync(dados) : dados);
    i += 30 + nomeTam + extra + tamanho;
  }
  return arquivos;
}

test("lojas e site não levam permissão de localhost; o manifest de desenvolvimento continua com ela", () => {
  assert.ok(BASE.host_permissions.includes("http://127.0.0.1/*"), "controle: o manifest de desenvolvimento tem localhost");
  for (const alvo of ["chrome", "firefox"]) {
    const m = manifestPara(BASE, alvo);
    assert.ok(!m.host_permissions.some((h) => /127\.0\.0\.1|localhost/.test(h)), alvo);
    assert.ok(m.host_permissions.includes("https://jobdragon.works/*"), alvo);
  }
});

test("a descrição cabe no limite da Chrome Web Store (132 caracteres) em todos os pacotes", () => {
  for (const alvo of ["chrome", "firefox"]) {
    const d = manifestPara(BASE, alvo).description;
    assert.ok(d.length <= 132, `${alvo}: descrição com ${d.length} caracteres (máximo 132)`);
  }
});

test("Chrome usa service worker; Firefox usa background.scripts, id próprio e declara os dados enviados", () => {
  const chrome = manifestPara(BASE, "chrome");
  assert.equal(chrome.background.service_worker, "background.js");
  assert.equal(chrome.browser_specific_settings, undefined);

  const firefox = manifestPara(BASE, "firefox");
  assert.deepEqual(firefox.background, { scripts: ["background.js"], type: "module" });
  assert.equal(firefox.browser_specific_settings.gecko.id, ID_FIREFOX);
  assert.ok(firefox.browser_specific_settings.gecko.data_collection_permissions.required.includes("authenticationInfo"));
  assert.equal(firefox.version, BASE.version);
});

test("Firefox para Android: declarado, e a página de opções vai em options_ui (o Android não tem options_page)", () => {
  assert.ok(BASE.options_page, "controle: o manifest de desenvolvimento usa options_page");
  const firefox = manifestPara(BASE, "firefox");
  assert.equal(firefox.options_page, undefined);
  assert.deepEqual(firefox.options_ui, { page: BASE.options_page, open_in_tab: true });
  assert.ok(firefox.browser_specific_settings.gecko_android.strict_min_version);
  assert.equal(manifestPara(BASE, "chrome").options_page, BASE.options_page);
});

test("o pacote da loja tem o manifest na raiz e só arquivos de execução (sem testes nem package.json)", () => {
  const arquivos = abrir(pacote("firefox"));
  assert.ok(arquivos.has("manifest.json"));
  assert.ok(arquivos.has("background.js") && arquivos.has("popup.html") && arquivos.has("icone-128.png"));
  assert.ok(![...arquivos.keys()].some((nome) => nome.includes(".test.") || nome === "package.json"));
  assert.equal(JSON.parse(arquivos.get("manifest.json")).browser_specific_settings.gecko.id, ID_FIREFOX);
  assert.ok(!ARQUIVO_DA_EXTENSAO.test("comum.test.mjs") && !ARQUIVO_DA_EXTENSAO.test("../segredo.js"));
});

test("zip determinístico e legível: mesma entrada, mesmos bytes, conteúdo de volta igual", () => {
  const entrada = [["a.txt", Buffer.from("olá")], ["b/c.js", Buffer.from("x".repeat(1000))]];
  assert.ok(zip(entrada).equals(zip(entrada)));
  const lido = abrir(zip(entrada));
  assert.equal(lido.get("a.txt").toString(), "olá");
  assert.equal(lido.get("b/c.js").length, 1000);
});

test("o zip do site fica numa pasta e é o pacote do Chrome", () => {
  const site = abrir(pacote("chrome", "jobdragon-extensao/"));
  assert.ok([...site.keys()].every((nome) => nome.startsWith("jobdragon-extensao/")));
  assert.equal(JSON.parse(site.get("jobdragon-extensao/manifest.json")).background.service_worker, "background.js");
});
