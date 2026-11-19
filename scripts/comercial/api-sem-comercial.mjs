#!/usr/bin/env node
// Confere que a API do espelho público (#258) compila e sobe sem o código comercial (#263): copia a API para uma pasta
// temporária, apaga o pacote comercial, os testes comerciais e as migrações comerciais, e roda os testes do núcleo que
// mais dependem do que mudou (contas, login e suspensão). Não toca na pasta de trabalho.
import { spawnSync } from "node:child_process";
import { cpSync, existsSync, mkdtempSync, rmSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(dirname(fileURLToPath(import.meta.url)), "..", "..");
const api = join(root, "src", "jobdragonquest-api");
const work = mkdtempSync(join(tmpdir(), "api-sem-comercial-"));
const copia = join(work, "api");
try {
  cpSync(api, copia, { recursive: true, filter: (src) => !src.startsWith(join(api, "target")) });
  for (const pasta of ["src/main/java/dev/jobdragonquest/comercial", "src/test/java/dev/jobdragonquest/comercial", "src/main/resources/db/migration-comercial"]) {
    rmSync(join(copia, pasta), { recursive: true, force: true });
    if (existsSync(join(copia, pasta))) throw new Error(`não consegui apagar ${pasta}`);
  }
  const testes = "ContaSuspensaTest,ApagarContaTest,AuthIntegrationTest,PersonalTokenIntegrationTest,AccountSettingsTest";
  const r = spawnSync("./mvnw", ["-q", "-B", "-ntp", "-o", "-Dcheckstyle.skip", "-Djacoco.skip=true", `-Dtest=${testes}`, "test"], {
    cwd: copia,
    encoding: "utf8",
    timeout: 900_000,
  });
  if (r.status !== 0) {
    console.error((r.stdout + r.stderr).slice(-3000));
    process.exit(1);
  }
  console.log("API_SEM_COMERCIAL_OK");
} finally {
  rmSync(work, { recursive: true, force: true });
}
