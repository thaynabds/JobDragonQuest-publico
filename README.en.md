<p align="center">
  <img src="docs/assets/logo.png" alt="Job Dragon logo: a purple dragon with a headset and laptop tracking job applications" width="220">
</p>

# Job Dragon

**Burn through the stages of your job search.**

> Language: [Português](README.md) | **English** | [Español](README.es.md)

[![Version](https://img.shields.io/badge/version-0.9.1-7c3aed)](https://github.com/thaynabds/JobDragonQuest-publico/releases/tag/v0.9.1)
[![License](https://img.shields.io/badge/license-all%20rights%20reserved-6b7280)](#license)
[![CI](https://github.com/thaynabds/JobDragonQuest-publico/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/thaynabds/JobDragonQuest-publico/actions/workflows/ci.yml)
[![Tests](https://img.shields.io/badge/tests-519%20passing-16a34a)](#quality-and-security)
[![Java](https://img.shields.io/badge/Java-21-ea580c)](src/jobdragon-api)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-16a34a)](src/jobdragon-api)
[![React](https://img.shields.io/badge/React-19-0891b2)](src/jobdragon-web)

**A job search platform live at [jobdragon.works](https://jobdragon.works): it finds jobs, shows how well they match and applies for you, in Brazil and abroad.**

**Author:** [Thayná Batista da Silva](https://github.com/thaynabds) · **Repository:** [public](https://github.com/thaynabds/JobDragonQuest-publico) · **Version:** 0.9.1

## Use it now

Job Dragon is live at **[https://jobdragon.works](https://jobdragon.works)** and open to customers: create an account and use every feature free for **5 days**, no card needed. Then pick a plan (Essencial, Pro or Elite) through Mercado Pago in Brazil or Paddle abroad. This repository is the source code, published read-only.

**This code is read-only.** There is no license to install, run, copy, modify or host Job Dragon, or to use it to train AI (see [License](#license)). The browser extension is also distributed only to users of the official version.

## The problem

People looking for tech jobs apply through many channels at once: LinkedIn, Gupy, Greenhouse, company websites, Instagram posts, Facebook groups, email and referrals. Each channel reports progress (or doesn't) in its own way. The result: matching jobs slip by, processes are forgotten, and applications go out without understanding the requirements.

Job Dragon brings it all into one explainable hub:
- it **watches** websites, ATSs and social networks, many at once and for several profiles;
- it **analyzes** how each job matches each profile, showing the reason for every requirement;
- it **tracks** every application, from any origin, based on evidence;
- it **shows** what needs your attention.

## Features

### Implemented (v0.9.1)

| Area | What it does |
|---|---|
| Resume and career | Live preview, per-item visibility, Word download, career assistants run by the AI connected through MCP (free) and a screening answers base |
| Public exams | Stages and deadlines, watched official pages, PDF reading, possible mentions by name and registration, and a warning when a document could not be read |
| Languages | Search in Portuguese, English and Spanish; full dashboard in those three and main screens in French, Italian, Chinese, Japanese, Hindi, Arabic, Bengali, Russian and Indonesian |
| Documents | Versioned résumés, cover letters, certificates and application attachments (up to 5 MB, type checked by content, only your account sees them). Update your résumé by sending a PDF certificate, a Word file, a link or a photo: the text is read on your computer (PDF with Apache PDFBox, photo with Tesseract if installed or through your AI) and becomes a proposed item you check before it goes into the profile |
| Résumé and career | Résumé from the profile, general or tailored to the job (only reorders and highlights, never makes things up), ready to print as PDF from the browser; cover letter per job; interview prep; most requested skills and salary range from the collected jobs. All local and free |
| Accounts | Sign-up and login with Argon2id, 15-minute sessions renewed by a rotating refresh token (everything is revoked if it is stolen), lockout after failed attempts |
| Account and help | Show password, stay signed in, change name, e-mail and password, recovery codes, non-expiring tokens, collapsible menu, "i" help on fields and new-version notice |
| Documents and currencies | Reads PDF, Word, ODT, Excel, ODS, CSV, Markdown and photos, splits the résumé into items to review; résumé and letter in the job language; currency converter |
| Profiles | Several independent, complete profiles: headline, summary, current title, city, state and country, countries where you can work and visa sponsorship, availability (date, notice period, travel, relocation), employment types (full-time, contractor, internship, trainee, apprenticeship and others), work modes, expected and current salary by period and currency, professional links, keywords and companies to avoid, industries, **seniority from apprentice to executive** (13 levels), **skills with level and time in years, months and days**, **languages typed by full name** (including sign languages) with CEFR level, detailed history (experience, education with degree and status, courses with hours, certifications with credential and expiration, projects, volunteering, awards and publications), a default cover letter and ready answers for application forms. Sensitive data (disability) only if you want |
| Watched sources | Create and edit **in bulk**, each source linked to **one or more profiles**. **Automatic collection** through the public APIs of Greenhouse, Lever, SmartRecruiters and Ashby, with a background scheduler, backoff after failures, history and one collection at a time. **Reminders** for LinkedIn, Instagram, Facebook, Gupy and other platforms that do not allow automated collection |
| Jobs | Manual entry or collection, deduplicated by canonical URL and by company, title and location. Technologies mentioned in the description become requirements Favorites and a search for similar jobs (to favorites or to your latest applications), with an adjustable similarity score and explanation. Add a job from its link (reads the page structured data, protected against internal network access) and import your history from CSV without duplicates. |
| Match | 0–100 score with the reason for each requirement. Eliminatory blockers kept apart from the score: work mode, city, language, seniority and the profile filters (excluded companies and keywords, required keywords, contract type, work country, minimum salary). Automatic collection already drops what is outside the preferences. APPLY only when every mandatory requirement is met. Automatic choice of the best profile On each job: "Analyze questions and answers" (answers taken from the profile, missing data flagged, nothing made up) and "Review application before sending". |
| Applications | A hub for applications from any origin, with 19 stages. Every change records source, evidence and confidence. Uncertainty becomes a suggestion. Silence never becomes a rejection. No duplicates Select several on the board to change their stage or discard them at once. Recruiter and hiring manager contacts on each application: logging a conversation moves it to Recruiter contact. Each profile chooses what happens to a matching job: just keep it, send it to the review queue (approve or discard, one by one or in bulk) or prepare it right away. Nothing is sent on its own. |
| Notifications | **Dashboard pop-ups** (high priority stays until closed), **system notifications** and **sound**, a bell with counter and history, and a settings screen. The API creates notifications for stage changes made by email, agent or system, required actions, technical tests, interview and deadline reminders with configurable lead time, suggestions, failing or due sources, stale applications and new jobs per source (with a minimum score). Settings per stage, type and source (on, pop-up, system, sound), quiet hours in the account time zone, snooze and mark as read, never repeating a notification |
| Access tokens | Personal tokens for integrations (MCP server, Congo plugin): shown only once, stored only as a hash, valid for 1 to 365 days, at most 10 active, revocable at any time. A token cannot create or revoke other tokens |
| Accessibility | Accessibility center (draggable ♿ button or Alt+A) with the Congo Grey Parrot themes (light, dark, high contrast, Kuro, PinkVoid, RedVoid, YellowVoid), the Congo color filters (invert, smart invert, protanopia, deuteranopia, tritanopia and monochrome, using the Android Daltonizer matrices) and the a11y-widget features: text size from 80% to 140%, a dyslexia-friendly font served by the dashboard itself, line height, spacing, highlighted links and headings, paused animations and videos, big cursor, keyboard focus, reading guide, read aloud, hidden images, contrast and saturation. Skip link and support for the system "reduce motion" setting Preferences are saved to the account and come back after logging in on another browser. |
| MCP server | MCP server (stdio) so an AI (Claude, Cursor and others) can use Job Dragon: summary, to-dos, notifications, profiles, jobs, match, applications and watched sources, in 30 tools. No data deletion; stage changes come in as an agent and, with low confidence, become suggestions for you to confirm. It only talks to the local API (or explicitly allowed HTTPS), with a personal token that never shows up in responses |
| Congo Grey Parrot | Plugin for the [Congo Grey Parrot](https://github.com/thaynabds/CongoGreyParrot) Discord bot: Job Dragon notifications by direct message, even with the dashboard closed, plus `/jobdragon resumo`, `/jobdragon avisos` and `/jobdragon pendencias`, used only in the private chat with the bot and answered only to you. Install with `scripts/conectar-congo.sh`, then `/funcoes ativar jobdragon` on Discord. Completely free |
| Web dashboard | Overview, to-do center with direct actions, filtered Kanban, detail with history, profiles, sources and jobs, in Portuguese, English and Spanish, with the browser language detected on first visit. New languages are created automatically by `scripts/novo-idioma.mjs` |
| Operations | One command starts database, API and dashboard, on 127.0.0.1 only. Smoke and real collection tests. CI on GitHub Actions |

### Planned

| Next | Description |
|---|---|
| Gmail and Outlook directly | OAuth with minimal scopes and never deleting email. It is free, but each person must create their own app on Google or Microsoft. Meanwhile, your AI connected to your email records replies as evidence through MCP, at no cost |

AI agents (questions, review, résumé, letter, interview), the browser extension and documents are already done: see the table above.

The status of each requirement is in [docs/requisitos.md](docs/requisitos.md) and the order of the next deliveries in [docs/roadmap.md](docs/roadmap.md) (in Portuguese).

## Documentation

| Document | Contents |
|---|---|
| [Project charter](docs/project-charter.md) | Rationale, vision, SMART goals, scope, stakeholders and audience |
| [Requirements](docs/requisitos.md) | Numbered, traceable functional and non-functional requirements and business rules |
| [Use cases](docs/casos-de-uso.md) | Actors and main, alternative and exception flows |
| [User stories](docs/user-stories.md) | Stories with Gherkin acceptance criteria |
| [Diagrams](docs/diagramas.md) | C4 (context, containers, components), classes, ERD and state machine |
| [Architecture](docs/arquitetura.md) | Decisions (ADRs) and rationale |
| [Data model](docs/modelo-dados.md) | Tables, deduplication, states and retention |
| [API](docs/api.md) | REST API v1 reference |
| [Security](docs/seguranca.md) | Threat model, controls and tests |
| [Integrations](docs/integracoes.md) | What each platform allows and how |
| [Roadmap](docs/roadmap.md) | Status and next deliveries |
| [Governance](docs/governanca.md) | Main repository × public mirror and how to audit the process |
| [Issue and PR history](docs/historico-issues-prs.md) | Every issue and PR of the main repository, with the issue each PR closes |
| [Documentation index](docs/README.md) | All documents and the docs × code sync rule |

Also: [CHANGELOG](CHANGELOG.md) (changes per version), [CONTRIBUTING](CONTRIBUTING.md) (how to contribute), [SECURITY](SECURITY.md) (how to report a vulnerability) and [LICENSE](LICENSE). These documents are in Portuguese.

## Languages

The dashboard comes in Portuguese, English and Spanish. On the first visit, the language follows the order set in the browser, and the choice is saved. To create another language automatically:

```bash
node scripts/novo-idioma.mjs fr --nome "Français" --tradutor http://127.0.0.1:5000
```

The translator is any LibreTranslate-compatible service. The default is LibreTranslate running on your own computer, so the texts never leave the machine. A remote address is accepted only over HTTPS. `{x}` placeholders are protected: if a translation breaks one, the sentence stays in Portuguese and shows up in the review list. Without a translator, `--sem-traduzir` copies the Portuguese text for human review.

## Architecture and structure

A modular monolith in Java 21 + Spring Boot 4.1 (PostgreSQL, Flyway) and a dashboard in React 19 + TypeScript + Vite 7. Modules are split by responsibility and can become separate services when there is a reason to ([ADRs](docs/arquitetura.md)).

```
JobDragon/
├── docs/                 documentation (charter, requirements, use cases, stories, diagrams...)
├── src/
│   ├── jobdragon-api/       REST API (Spring Boot): identity, profiles, jobs, matching, applications, sources, dashboard
│   └── jobdragon-web/       web dashboard (React + TypeScript)
├── scripts/              setup, run, smoke tests and gate verifiers
├── .github/workflows/    continuous integration
├── AGENTS.md             rules for coding agents (OpenCode)
└── opencode.json         restrictive OpenCode configuration
```

## Branch flow (Git Flow)

| Branch | Purpose | Receives from | Rule |
|---|---|---|---|
| `main` | Production: only tagged stable versions | `develop`, through a release PR | Never takes direct commits. Each release gets an annotated SemVer tag (`v0.1.0`, `v0.2.0`, `v0.3.0`) |
| `develop` | Integration of finished work | `feature/*` and `fix/*`, through PRs | Every PR references its issue with `Closes #N` |
| `feature/issue-NN-description` | One feature, documentation or tooling issue | branches off `develop` | Atomic Conventional Commits: `feat(sources): ... (#9)` |
| `fix/issue-NN-description` | Fix for a defect recorded in an issue | branches off `develop` | `fix(scope): ... (#31)` |

```mermaid
gitGraph
    commit id: "v0.1.0" tag: "v0.1.0"
    branch develop
    checkout develop
    branch feature/issue-09-fontes-em-lote
    commit id: "feat(sources) #9"
    checkout develop
    merge feature/issue-09-fontes-em-lote
    branch fix/issue-31-coleta-concorrente
    commit id: "fix(sources) #31"
    checkout develop
    merge fix/issue-31-coleta-concorrente
    checkout main
    merge develop tag: "v0.2.0"
```

Issues and PRs live in the main repository, which is private; the public mirror gets the same code and the same tags. The full issue and PR history is in [docs/historico-issues-prs.md](docs/historico-issues-prs.md) and the reason for two repositories is in [docs/governanca.md](docs/governanca.md). How to contribute: [CONTRIBUTING](CONTRIBUTING.md).

## Quality and security

- **519 automated tests**: 315 in the API (unit and full-application integration tests), 151 in the dashboard, 28 in the MCP server, 12 in the Congo plugin and 13 in the browser extension. Plus an end-to-end browser test (Playwright) in CI and checks against the real running system: 26 smoke-test checks, 24 for notifications, 15 for an AI using Job Dragon through MCP, 29 for installation, and the real collection test.
- **Coverage:** the build fails below 80% line coverage in critical modules. Overall API coverage is 91.9% (lines) today. The p95 of the main reads is at most 103 ms (target: 300 ms).
- **CI on every push and PR:** tests for all five parts, dashboard lint, commit message checks and dependency scanning. Each run shows the test totals in its summary, and the test and coverage reports are kept as artifacts for 30 days.
- **Security** ([details](docs/seguranca.md)):
  - per-user isolation (someone else's resource returns 404);
  - Argon2id and rotating refresh tokens with reuse detection;
  - protection against CSRF, XSS, SQL injection and SSRF;
  - rate and request-size limits;
  - CSP in the dashboard;
  - services on 127.0.0.1 only;
  - secrets kept out of Git;
  - personal access tokens stored only as a hash, unable to create other tokens and revocable at once;
  - MCP server without deletion tools, with validated arguments and responses marked as untrusted data;
  - automatic leak audit (secrets, personal data, metadata and logs);
  - 0 known vulnerabilities in the API (including transitive), dashboard and MCP dependencies (`npm audit` and OSV-Scanner in CI).

## License

All rights reserved. The code is public for reading only: installing, running, copying, modifying, commercial use, hosting or using it to train AI is not allowed without the author's written permission. To see the system working, use the official hosted version. Full text in [LICENSE](LICENSE).
