// G50: os três READMEs públicos abrem com "Ver funcionando" e não ensinam a instalar nem a rodar, porque a licença não
// permite (#261). As instruções de instalação ficam só no repositório privado (docs/comercial/instalacao.md, fora do
// espelho, #258), com requisitos, comandos prontos e como conferir; os comandos são testados de verdade: clona o
// espelho público e roda a checagem de pré-requisitos do instalador.
import { existsSync, mkdtempSync, readFileSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

import { check, finish, ROOT, run } from "./lib.mjs";

const titles = { "README.md": "Ver funcionando", "README.en.md": "See it running", "README.es.md": "Verlo funcionando" };
for (const [file, title] of Object.entries(titles)) {
  const text = readFileSync(join(ROOT, file), "utf8");
  const first = text.split(/\n(?=## )/).find((part) => part.startsWith("## "));
  check(`${file}: a primeira seção é "${title}"`, first?.startsWith(`## ${title}\n`), first?.split("\n")[0]);
  check(`${file}: não ensina a instalar nem a rodar`, !/scripts\/instalar\.sh|git clone|scripts\/iniciar\.sh|conectar-mcp/.test(text));
  check(`${file}: diz que o código é só para leitura e aponta a licença`, /(LICENSE|#licen)/.test(first ?? "") && /(leitura|read-only|lectura)/.test(first ?? ""));
}

const guia = join(ROOT, "docs", "comercial", "instalacao.md");
let commands = null;
if (!existsSync(guia)) {
  check("guia privado de instalação existe (docs/comercial/instalacao.md)", false, "rode no repositório privado");
} else {
  const section = readFileSync(guia, "utf8");
  check("guia privado lista os requisitos", /Java 21/.test(section) && /Node 22/.test(section) && /PostgreSQL/.test(section));
  const lines = (section.match(/```bash\n([\s\S]*?)```/)?.[1] ?? "").trim().split("\n");
  const clone = lines[0]?.match(/^git clone (\S+) (\S+)$/);
  check("guia privado clona numa pasta com nome definido", Boolean(clone), lines[0]);
  check("guia privado entra na mesma pasta que clonou", clone && lines[1] === `cd ${clone[2]}`, lines[1]);
  check("guia privado instala com um comando", lines[2] === "scripts/instalar.sh", lines[2]);
  check("guia privado diz como conferir que funcionou", section.includes("INSTALACAO_CONCLUIDA") && section.includes("http://127.0.0.1:5173"));
  if (clone) commands = { url: clone[1], dir: clone[2] };
}

const installer = readFileSync(join(ROOT, "scripts/instalar.sh"), "utf8");
check("o instalador termina com INSTALACAO_CONCLUIDA", installer.includes('echo "INSTALACAO_CONCLUIDA"'));
const vite = readFileSync(join(ROOT, "src/jobdragonquest-web/vite.config.ts"), "utf8");
check("o painel sobe na porta que o README diz", /5173/.test(vite) || !/port:/.test(vite));

if (commands) {
  const work = mkdtempSync(join(tmpdir(), "jdq-readme-"));
  try {
    const cloned = run("git", ["clone", "--depth", "1", "-q", commands.url, commands.dir], { cwd: work, timeout: 300_000 });
    check("o git clone do README funciona", cloned.status === 0, cloned.stderr.slice(-300));
    const pre = run("bash", ["scripts/instalar.sh", "--verificar"], { cwd: join(work, commands.dir), timeout: 300_000 });
    check("a checagem do instalador roda na pasta clonada", pre.status === 0 && pre.stdout.includes("PRE_REQUISITOS_OK"),
      (pre.stdout + pre.stderr).slice(-300));
  } finally {
    rmSync(work, { recursive: true, force: true });
  }
}
finish("README_RAPIDO_OK");
