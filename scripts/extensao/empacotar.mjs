// Empacota a extensão do navegador a partir de extensao-navegador/, sem dependências.
//
//   node scripts/extensao/empacotar.mjs              gera os três pacotes
//   node scripts/extensao/empacotar.mjs --verificar  falha se o zip do site estiver diferente do código (roda no CI)
//
// Pacotes (zip determinístico: mesma entrada, mesmos bytes):
//   src/jobdragon-web/public/extensao-jobdragon.zip   download do site (pasta para "Carregar sem compactação")
//   dist-extensao/jobdragon-chrome.zip                 envio para a Chrome Web Store
//   dist-extensao/jobdragon-firefox.zip                envio para addons.mozilla.org
// O manifest de cada um sai de manifest.json: as lojas e o site não levam permissão para localhost (só desenvolvimento),
// o Chrome usa service worker e o Firefox usa background.scripts, id próprio e a declaração de dados coletados.
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { crc32, deflateRawSync } from "node:zlib";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "../..");
const ORIGEM = join(ROOT, "extensao-navegador");
const SITE = join(ROOT, "src/jobdragon-web/public/extensao-jobdragon.zip");
const DIST = join(ROOT, "dist-extensao");

/** Só o que a extensão usa em tempo de execução: testes, package.json e arquivos ocultos ficam fora. */
export const ARQUIVO_DA_EXTENSAO = /^(?!.*\.test\.)[a-z0-9-]+\.(js|html|css|png)$/;

export const ID_FIREFOX = "extensao@jobdragon.works";

const HOSTS_DE_DESENVOLVIMENTO = new Set(["http://127.0.0.1/*", "http://localhost/*"]);

export function manifestPara(base, alvo) {
  const m = structuredClone(base);
  m.host_permissions = (m.host_permissions ?? []).filter((h) => !HOSTS_DE_DESENVOLVIMENTO.has(h));
  delete m.browser_specific_settings;
  if (alvo === "firefox") {
    m.background = { scripts: ["background.js"], type: "module" };
    // O Firefox para Android não tem options_page: a mesma página abre numa aba pelo options_ui (vale no computador também).
    if (m.options_page) {
      m.options_ui = { page: m.options_page, open_in_tab: true };
      delete m.options_page;
    }
    m.browser_specific_settings = {
      // Versões a partir das quais o Firefox entende a declaração de dados coletados (computador e Android).
      gecko_android: { strict_min_version: "142.0" },
      gecko: {
        id: ID_FIREFOX,
        strict_min_version: "140.0",
        // A extensão manda para a conta da própria pessoa no Job Dragon: o endereço e o texto da vaga aberta, as
        // respostas que ela digitou no formulário (para reaproveitar) e o token pessoal que ela mesma colou.
        data_collection_permissions: { required: ["websiteActivity", "websiteContent", "personallyIdentifyingInfo", "authenticationInfo"] },
      },
    };
  } else {
    m.background = { service_worker: "background.js", type: "module" };
  }
  return m;
}

// Zip mínimo (deflate), com data fixa para o resultado não mudar entre execuções.
const DATA_DOS = (((2026 - 1980) << 9) | (1 << 5) | 1) & 0xffff;
const HORA_DOS = 0;

export function zip(arquivos) {
  const locais = [];
  const centrais = [];
  let deslocamento = 0;
  for (const [nome, conteudo] of arquivos) {
    const nomeBytes = Buffer.from(nome, "utf8");
    const comprimido = deflateRawSync(conteudo, { level: 9 });
    const crc = crc32(conteudo) >>> 0;
    const local = Buffer.alloc(30);
    local.writeUInt32LE(0x04034b50, 0);
    local.writeUInt16LE(20, 4);
    local.writeUInt16LE(0x0800, 6);
    local.writeUInt16LE(8, 8);
    local.writeUInt16LE(HORA_DOS, 10);
    local.writeUInt16LE(DATA_DOS, 12);
    local.writeUInt32LE(crc, 14);
    local.writeUInt32LE(comprimido.length, 18);
    local.writeUInt32LE(conteudo.length, 22);
    local.writeUInt16LE(nomeBytes.length, 26);
    local.writeUInt16LE(0, 28);
    locais.push(local, nomeBytes, comprimido);
    const central = Buffer.alloc(46);
    central.writeUInt32LE(0x02014b50, 0);
    central.writeUInt16LE(20, 4);
    central.writeUInt16LE(20, 6);
    central.writeUInt16LE(0x0800, 8);
    central.writeUInt16LE(8, 10);
    central.writeUInt16LE(HORA_DOS, 12);
    central.writeUInt16LE(DATA_DOS, 14);
    central.writeUInt32LE(crc, 16);
    central.writeUInt32LE(comprimido.length, 20);
    central.writeUInt32LE(conteudo.length, 24);
    central.writeUInt16LE(nomeBytes.length, 28);
    central.writeUInt32LE(0, 30);
    central.writeUInt32LE(0, 34);
    central.writeUInt32LE((0o100644 * 0x10000) >>> 0, 38);
    central.writeUInt32LE(deslocamento, 42);
    centrais.push(central, nomeBytes);
    deslocamento += 30 + nomeBytes.length + comprimido.length;
  }
  const diretorio = Buffer.concat(centrais);
  const fim = Buffer.alloc(22);
  fim.writeUInt32LE(0x06054b50, 0);
  fim.writeUInt16LE(arquivos.length, 8);
  fim.writeUInt16LE(arquivos.length, 10);
  fim.writeUInt32LE(diretorio.length, 12);
  fim.writeUInt32LE(deslocamento, 16);
  return Buffer.concat([...locais, diretorio, fim]);
}

export function pacote(alvo, prefixo = "") {
  const base = JSON.parse(readFileSync(join(ORIGEM, "manifest.json"), "utf8"));
  const arquivos = readdirSync(ORIGEM).filter((nome) => ARQUIVO_DA_EXTENSAO.test(nome)).sort()
    .map((nome) => [prefixo + nome, readFileSync(join(ORIGEM, nome))]);
  const manifest = Buffer.from(JSON.stringify(manifestPara(base, alvo), null, 2) + "\n", "utf8");
  return zip([[prefixo + "manifest.json", manifest], ...arquivos]);
}

function principal() {
  const site = pacote("chrome", "jobdragon-extensao/");
  if (process.argv[2] === "--verificar") {
    if (!readFileSync(SITE).equals(site)) {
      console.error("O zip da extensão no site está diferente do código. Rode: node scripts/extensao/empacotar.mjs");
      process.exit(1);
    }
    console.log("EXTENSAO_DO_SITE_EM_DIA");
    return;
  }
  writeFileSync(SITE, site);
  mkdirSync(DIST, { recursive: true });
  writeFileSync(join(DIST, "jobdragon-chrome.zip"), pacote("chrome"));
  writeFileSync(join(DIST, "jobdragon-firefox.zip"), pacote("firefox"));
  console.log("Pacotes gerados: site, Chrome e Firefox.");
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) principal();
