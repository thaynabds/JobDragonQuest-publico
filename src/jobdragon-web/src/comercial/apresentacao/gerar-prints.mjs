#!/usr/bin/env node
// Gera os prints da página de apresentação com dados fictícios (#260).
//
// SÓ rode contra uma instalação de teste com banco descartável: o script cria uma conta e dados de exemplo.
// Nenhum dado real entra nos prints: pessoa, empresas e links são inventados (domínio example.com).
//
// Uso (na pasta do painel, com a API e o painel de teste no ar):
//   PRINTS_BASE_URL=http://127.0.0.1:5173 node src/comercial/apresentacao/gerar-prints.mjs
/* global process, console, fetch, window, document, PopStateEvent */
import { randomUUID } from "node:crypto";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

import { chromium } from "@playwright/test";

const BASE = process.env.PRINTS_BASE_URL ?? "http://127.0.0.1:5173";
if (!/^http:\/\/(127\.0\.0\.1|localhost)(:\d+)?$/.test(BASE)) {
  console.error("Por segurança, os prints só são gerados contra uma instalação local de teste (127.0.0.1 ou localhost).");
  process.exit(2);
}
const PASTA = join(dirname(fileURLToPath(import.meta.url)), "prints");
const EMAIL = `ana.exemplo.${Date.now()}@example.com`;
const SENHA = randomUUID();

async function api(caminho, { token, method = "GET", body, headers = {} } = {}) {
  const resposta = await fetch(`${BASE}${caminho}`, {
    method,
    headers: { "Content-Type": "application/json", Origin: BASE, ...(token ? { Authorization: `Bearer ${token}` } : {}), ...headers },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!resposta.ok) throw new Error(`${method} ${caminho}: ${resposta.status} ${await resposta.text()}`);
  return resposta.status === 204 ? null : resposta.json();
}

const habilidade = (name, level, years) => ({ name, level, years, months: null, days: null });

async function semear() {
  const { accessToken: token } = await api("/api/v1/auth/register", {
    method: "POST",
    body: { email: EMAIL, password: SENHA, displayName: "Ana Exemplo", locale: "pt-BR", timeZone: "America/Sao_Paulo" },
  });
  const perfil = await api("/api/v1/profiles", {
    token,
    method: "POST",
    body: {
      name: "Desenvolvedora Back-end Java",
      seniority: "JUNIOR",
      minMatchScore: 60,
      headline: "Desenvolvedora back-end Java com Spring Boot e PostgreSQL",
      summary: "Construo APIs REST seguras e testadas, com foco em código limpo e entrega contínua.",
      currentTitle: "Desenvolvedora Java",
      city: "Recife",
      stateRegion: "PE",
      country: "BR",
      desiredTitles: ["Desenvolvedor Java", "Desenvolvedor Back-end"],
      locations: ["Remoto", "Recife"],
      workModes: ["REMOTE", "HYBRID"],
      skills: [
        habilidade("Java", 4, 2),
        habilidade("Spring Boot", 4, 2),
        habilidade("PostgreSQL", 3, 2),
        habilidade("Docker", 3, 1),
        habilidade("React", 2, 1),
        habilidade("Git", 4, 3),
      ],
      languages: [
        { name: "Português", level: "NATIVE" },
        { name: "Inglês", level: "B2" },
      ],
    },
  });
  const vaga = (company, title, workMode, skills, location) => ({
    source: "MANUAL",
    url: `https://vagas.example.com/${company.toLowerCase().replace(/\W+/g, "-")}`,
    company,
    title,
    location,
    country: "BR",
    workMode,
    seniority: "JUNIOR",
    description: `${title} na ${company}. Empresa fictícia, criada só para demonstração.`,
    requirements: skills.map(([skill, kind]) => ({ kind, text: skill, skill, minYears: null })),
    languages: [],
  });
  const vagas = [
    vaga(
      "Acme Tecnologia",
      "Desenvolvedor Java Júnior",
      "REMOTE",
      [
        ["Java", "MANDATORY"],
        ["Spring Boot", "MANDATORY"],
        ["PostgreSQL", "DESIRED"],
      ],
      "Remoto",
    ),
    vaga(
      "Nuvem Azul",
      "Desenvolvedor Back-end",
      "HYBRID",
      [
        ["Java", "MANDATORY"],
        ["Docker", "DESIRED"],
      ],
      "Recife, PE",
    ),
    vaga(
      "Pixel Labs",
      "Engenheiro de Software Júnior",
      "REMOTE",
      [
        ["Java", "MANDATORY"],
        ["React", "DESIRED"],
        ["Kubernetes", "DESIRED"],
      ],
      "Remoto",
    ),
    vaga(
      "Órbita Sistemas",
      "Desenvolvedor Spring Boot",
      "REMOTE",
      [
        ["Spring Boot", "MANDATORY"],
        ["PostgreSQL", "MANDATORY"],
      ],
      "Remoto",
    ),
    vaga(
      "Caju Pagamentos",
      "Desenvolvedor Java",
      "ONSITE",
      [
        ["Java", "MANDATORY"],
        ["Kotlin", "MANDATORY"],
      ],
      "São Paulo, SP",
    ),
    vaga(
      "Rede Verde",
      "Analista Desenvolvedor Back-end",
      "HYBRID",
      [
        ["Java", "MANDATORY"],
        ["Git", "DESIRED"],
      ],
      "Recife, PE",
    ),
  ];
  const criadas = [];
  for (const corpo of vagas) criadas.push(await api("/api/v1/jobs", { token, method: "POST", body: corpo }));

  const etapas = [
    [0, ["SUBMITTED", "SCREENING", "INTERVIEW_SCHEDULED"]],
    [1, ["SUBMITTED", "TECH_TEST_PENDING"]],
    [2, ["SUBMITTED"]],
    [3, ["SUBMITTED", "RECRUITER_CONTACT"]],
    [5, []],
  ];
  for (const [indice, caminho] of etapas) {
    const job = criadas[indice];
    const candidatura = await api("/api/v1/applications", {
      token,
      method: "POST",
      headers: { "Idempotency-Key": randomUUID() },
      body: { origin: "MANUAL", jobId: job.id, profileId: perfil.id, state: "PREPARED" },
    });
    for (const toState of caminho) {
      await api(`/api/v1/applications/${candidatura.id}/transitions`, {
        token,
        method: "POST",
        body: { toState, source: "MANUAL", evidence: "Exemplo para a página de apresentação." },
      });
    }
  }
  return { perfil, vaga: criadas[0] };
}

async function main() {
  const { perfil, vaga } = await semear();
  const navegador = await chromium.launch({ channel: "chrome" });
  const pagina = await navegador.newPage({ viewport: { width: 1280, height: 800 }, colorScheme: "light", locale: "pt-BR" });
  await pagina.goto(`${BASE}/entrar`);
  await pagina.getByLabel("E-mail").fill(EMAIL);
  await pagina.locator('input[autocomplete="current-password"]').fill(SENHA);
  await pagina.getByRole("button", { name: "Entrar", exact: true }).click();
  await pagina.getByRole("heading", { name: "Visão geral" }).waitFor();

  const fotografar = async (caminho, arquivo, esperar) => {
    await pagina.evaluate((rota) => {
      window.history.pushState({}, "", rota);
      window.dispatchEvent(new PopStateEvent("popstate"));
    }, caminho);
    if (esperar) await esperar();
    await pagina.waitForTimeout(800);
    // Algumas telas consultam a API de tempos em tempos e nunca ficam "ociosas": aí vale a espera pelo "Carregando".
    await pagina.waitForLoadState("networkidle", { timeout: 5_000 }).catch(() => {});
    // Espera sumir todo "Carregando..." e esconde avisos flutuantes e o botão de acessibilidade, que tampam a tela.
    await pagina.waitForFunction(() => !document.body.innerText.includes("Carregando"), null, { timeout: 15_000 });
    await pagina.addStyleTag({ content: ".toast, .toasts, #a11y-btn { display: none !important; }" });
    await pagina.waitForTimeout(600);
    await pagina.screenshot({ path: join(PASTA, arquivo), type: "jpeg", quality: 82 });
    console.log(`print salvo: ${arquivo}`);
  };
  await fotografar("/", "painel.jpg");
  await fotografar(`/perfis/${perfil.id}`, "perfil.jpg");
  await fotografar(`/vagas/${vaga.id}`, "vagas.jpg");
  await fotografar(`/perfis/${perfil.id}/curriculo?vaga=${vaga.id}`, "curriculo.jpg");
  await fotografar("/candidaturas", "quadro.jpg");
  await navegador.close();
  console.log("PRINTS_OK");
}

main().catch((erro) => {
  console.error(erro.message);
  process.exit(1);
});
