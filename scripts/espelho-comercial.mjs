#!/usr/bin/env node
// Código comercial fora do espelho público (#258).
//
// As pastas abaixo existem só no repositório privado: painel de administração, planos, cobrança, cupons e regras de
// atividade suspeita. O espelho recebe a árvore de main e develop sem elas, e o núcleo nunca depende delas, para a
// versão pública continuar compilando e funcionando sozinha.
//
// Uso:
//   node scripts/espelho-comercial.mjs arvore <ref>   imprime o hash da árvore de <ref> sem as pastas comerciais
//   node scripts/espelho-comercial.mjs verificar      falha se algum arquivo do núcleo depender do código comercial
import { spawnSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), "..");

/** Pastas que nunca vão para o espelho público. Sempre terminam em "/". */
export const COMERCIAL = Object.freeze([
  "src/jobdragonquest-api/src/main/java/dev/jobdragonquest/comercial/",
  "src/jobdragonquest-api/src/test/java/dev/jobdragonquest/comercial/",
  "src/jobdragonquest-api/src/main/resources/db/migration-comercial/",
  "src/jobdragonquest-web/src/comercial/",
  "src/jobdragonquest-mcp/src/comercial/",
  "docs/comercial/",
  "scripts/comercial/",
]);

/**
 * Referências do núcleo que quebrariam a versão pública. Montadas em partes para este arquivo não casar consigo mesmo.
 * Java: qualquer uso do pacote comercial. TypeScript: import ou require de uma pasta "comercial".
 */
const PACOTE = new RegExp("dev\\.jobdragonquest\\." + "comercial\\b");
const IMPORTACAO = new RegExp("(\\bfrom\\s+|\\bimport\\s*\\(\\s*|\\brequire\\s*\\(\\s*)[\"'][^\"']*\\/" + "comercial(\\/|[\"'])");

/**
 * Únicas ligações permitidas, porque continuam funcionando quando a pasta não existe:
 * - application.yml pode listar classpath:db/migration-comercial (o Flyway ignora local que não existe);
 * - import.meta.glob("./comercial/...") no painel e no MCP (o Vite devolve um objeto vazio sem a pasta).
 * O Spring encontra o pacote comercial pela varredura de componentes, sem o núcleo citá-lo.
 */
const EXCECAO_ARQUIVO = /^src\/jobdragonquest-api\/src\/main\/resources\/application[^/]*\.(ya?ml|properties)$/;
const EXCECAO_LINHA = /import\.meta\.glob\s*\(/;

const TEXTO = /\.(java|kt|ts|tsx|js|mjs|cjs|jsx|ya?ml|properties|xml|json|sql|sh|py)$/;

function git(args, { cwd = ROOT, env } = {}) {
  const result = spawnSync("git", args, { cwd, encoding: "utf8", env: env ? { ...process.env, ...env } : process.env });
  if (result.status !== 0) {
    throw new Error(`git ${args.join(" ")} falhou: ${(result.stderr || result.stdout).trim()}`);
  }
  return result.stdout;
}

export function ehComercial(path) {
  return COMERCIAL.some((pasta) => path.startsWith(pasta));
}

/** Hash da árvore de `ref` sem as pastas comerciais. Usa um índice temporário: não toca no índice nem nos arquivos. */
export function arvoreFiltrada(ref, { cwd = ROOT } = {}) {
  const dir = mkdtempSync(join(tmpdir(), "espelho-"));
  const env = { GIT_INDEX_FILE: join(dir, "index") };
  try {
    git(["read-tree", `${ref}^{tree}`], { cwd, env });
    git(["rm", "-r", "-q", "--cached", "--ignore-unmatch", "--", ...COMERCIAL.map((pasta) => pasta.slice(0, -1))], { cwd, env });
    const tree = git(["write-tree"], { cwd, env }).trim();
    const sobrou = git(["ls-tree", "-r", "--name-only", tree], { cwd }).split("\n").filter(ehComercial);
    if (sobrou.length > 0) {
      throw new Error(`código comercial ainda na árvore filtrada: ${sobrou.slice(0, 5).join(", ")}`);
    }
    return tree;
  } finally {
    rmSync(dir, { recursive: true, force: true });
  }
}

/** Arquivos do núcleo que dependem do código comercial, com a linha. Vazio quando está tudo certo. */
export function dependenciasDoNucleo({ cwd = ROOT } = {}) {
  const problemas = [];
  const arquivos = git(["ls-files"], { cwd }).split("\n").filter(Boolean);
  for (const arquivo of arquivos) {
    if (ehComercial(arquivo) || !TEXTO.test(arquivo) || EXCECAO_ARQUIVO.test(arquivo)) continue;
    if (arquivo === "scripts/espelho-comercial.mjs" || arquivo === "scripts/espelho-comercial.test.mjs") continue;
    let conteudo;
    try {
      conteudo = readFileSync(join(cwd, arquivo), "utf8");
    } catch {
      continue;
    }
    conteudo.split("\n").forEach((linha, i) => {
      if (EXCECAO_LINHA.test(linha)) return;
      if (PACOTE.test(linha) || IMPORTACAO.test(linha)) problemas.push(`${arquivo}:${i + 1}`);
    });
  }
  return problemas;
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const [comando, ref] = process.argv.slice(2);
  try {
    if (comando === "arvore" && ref && !ref.startsWith("-")) {
      console.log(arvoreFiltrada(ref));
    } else if (comando === "verificar" && !ref) {
      const problemas = dependenciasDoNucleo();
      if (problemas.length > 0) {
        console.error("O núcleo depende do código comercial (a versão pública deixaria de compilar):");
        for (const problema of problemas) console.error(`  ${problema}`);
        process.exit(1);
      }
      console.log("NUCLEO_SEM_COMERCIAL_OK");
    } else {
      console.error("Uso: node scripts/espelho-comercial.mjs arvore <ref> | verificar");
      process.exit(2);
    }
  } catch (error) {
    console.error(error.message);
    process.exit(1);
  }
}
