// G31: o projeto se chama Job Dragon em tudo o que é versionado (exceto as migrações já aplicadas, que o Flyway
// confere pela soma) e o slogan aparece no painel, nos READMEs e no resumo em PDF.
import { readFileSync } from "node:fs";
import { join } from "node:path";

import { check, finish, ROOT, run } from "./lib.mjs";

const OLD = new RegExp(["job", "fly"].join(""), "i");
const files = run("git", ["ls-files"]).stdout.split("\n").filter(Boolean);
const textFiles = files.filter((file) => !/\.(png|pdf|woff2?|jar)$/i.test(file) && !/db\/migration\/V[1-5]__/.test(file) && file !== "docs/historico-issues-prs.md");
const leftovers = textFiles.filter((file) => OLD.test(file) || OLD.test(readFileSync(join(ROOT, file), "utf8")));
check(`nome antigo fora de ${textFiles.length} arquivos e caminhos`, leftovers.length === 0, leftovers.slice(0, 10).join(" "));
// Nome de 2026-11 (marca de terceiros): só pode sobrar no histórico, nas migrações já aplicadas e no nome dos
// repositórios do GitHub, que mudam à parte.
const OLD2 = new RegExp(["dragon", " ?", "quest"].join(""), "i");
const REPO = new RegExp("thaynabds\\\\?/Job" + ["Dragon", "Quest"].join("") + "(-publico)?", "g");
const historico = /^(CHANGELOG\.md|docs\/historico-issues-prs\.md|.*db\/migration[^/]*\/V\d+__.*\.sql)$/;
const sobras = textFiles.filter((file) => !historico.test(file)).filter((file) =>
  OLD2.test(file) || readFileSync(join(ROOT, file), "utf8").split("\n").some((l) => OLD2.test(l.replace(REPO, ""))));
check("nome Job Dragon em tudo (fora histórico e URL do repositório)", sobras.length === 0, sobras.slice(0, 10).join(" "));
check("pastas renomeadas", ["src/jobdragon-api/pom.xml", "src/jobdragon-web/package.json", "src/jobdragon-mcp/package.json"].every((f) => files.includes(f)));
const slogans = {
  "README.md": "Queime as etapas da sua procura por vagas.",
  "README.en.md": "Burn through the stages of your job search.",
  "README.es.md": "Quema etapas en tu búsqueda de empleo.",
};
for (const [file, slogan] of Object.entries(slogans)) {
  const text = readFileSync(join(ROOT, file), "utf8");
  check(`${file} com o nome e o slogan`, text.includes("# Job Dragon") && text.includes(slogan));
}
const locales = ["pt-BR", "en", "es"].map((l) => readFileSync(join(ROOT, "src/jobdragon-web/src/i18n/locales", `${l}.ts`), "utf8"));
check("painel com o nome e o slogan nos 3 idiomas", locales.every((t) => t.includes('"app.name": "Job Dragon"')) &&
  ["Queime as etapas", "Burn through the stages", "Quema etapas"].every((s, i) => locales[i].includes(s)));
const pdf = run("pdftotext", ["docs/resumo-jobdragon.pdf", "-"]).stdout;
check("resumo em PDF com o nome novo e o slogan", pdf.includes("Job Dragon") && pdf.includes("Queime as etapas") && !OLD.test(pdf));
const remote = run("git", ["remote", "get-url", "origin"]).stdout;
check("remoto aponta para o repositório do GitHub (trocar o nome dele fica à parte)", /thaynabds\/JobDragonQuest(\.git)?\s*$/.test(remote));
finish("NOME_OK");
