// Página de apresentação da versão hospedada (#260): o que a pessoa vê na primeira visita, antes de entrar.
// Explica o produto com prints reais (dados fictícios), mostra os planos e leva ao teste grátis.
// Sem estilo inline (a CSP de produção não permite) e sem depoimento ou número de resultado inventado.
import { useState } from "react";
import { Link } from "react-router";

import { LanguageSelect } from "../../components/LanguageSelect";
import { useI18n } from "../../i18n/I18nContext";
import "./apresentacao.css";
import { desconto, MESES, PERIODOS, PRECOS, reais, total, type Periodo, type PlanoId } from "./planos";
import curriculo from "./prints/curriculo.jpg";
import painel from "./prints/painel.jpg";
import perfil from "./prints/perfil.jpg";
import quadro from "./prints/quadro.jpg";
import vagas from "./prints/vagas.jpg";
import { preencher, textosPara } from "./textos";

const PRINTS_DOS_PASSOS = [perfil, vagas, curriculo, quadro];
const PLANOS: PlanoId[] = ["essencial", "pro", "elite"];
const CADASTRO = "/entrar?modo=cadastro";

function Print({ src, alt }: { src: string; alt: string }) {
  return (
    <figure className="ap-print">
      <div className="ap-print-barra" aria-hidden="true">
        <span />
        <span />
        <span />
      </div>
      <img src={src} alt={alt} loading="lazy" width="1280" height="800" />
    </figure>
  );
}

export function Apresentacao() {
  const { t, locale } = useI18n();
  const x = textosPara(locale);
  const [periodo, setPeriodo] = useState<Periodo>("trimestral");

  return (
    <div className="ap" data-apresentacao>
      <header className="ap-topo">
        <a className="ap-marca" href="/">
          <img src="/logo.png" alt="" width="36" height="36" />
          <strong>{t("app.name")}</strong>
        </a>
        <nav className="ap-menu" aria-label={t("app.name")}>
          <a href="#como">{x.menuComo}</a>
          <a href="#ia">{x.menuIa}</a>
          <a href="#planos">{x.menuPlanos}</a>
          <a href="#duvidas">{x.menuDuvidas}</a>
        </nav>
        <div className="ap-topo-acoes">
          <LanguageSelect />
          <a className="ap-link" href="/entrar">
            {x.entrar}
          </a>
          <a className="ap-botao" href={CADASTRO}>
            {x.testar}
          </a>
        </div>
      </header>

      <main>
        <section className="ap-hero">
          <div className="ap-hero-texto">
            <p className="ap-selo">{t("app.tagline")}</p>
            <h1>{x.heroTitulo}</h1>
            <p className="ap-lead">{x.heroTexto}</p>
            <div className="ap-acoes">
              <a className="ap-botao ap-botao-grande" href={CADASTRO}>
                {x.testar}
              </a>
              <a className="ap-link" href="#como">
                {x.menuComo} ↓
              </a>
            </div>
            <p className="ap-pequeno">{x.semCartao}</p>
          </div>
          <Print src={painel} alt={x.heroAlt} />
        </section>

        <section id="como" className="ap-secao">
          <h2>{x.comoTitulo}</h2>
          <ol className="ap-passos">
            {x.passos.map((passo, i) => (
              <li key={passo.titulo} className="ap-passo">
                <div className="ap-passo-texto">
                  <span className="ap-numero" aria-hidden="true">
                    {i + 1}
                  </span>
                  <h3>{passo.titulo}</h3>
                  <p>{passo.texto}</p>
                </div>
                <Print src={PRINTS_DOS_PASSOS[i] ?? painel} alt={passo.alt} />
              </li>
            ))}
          </ol>
        </section>

        <section id="ia" className="ap-secao ap-destaque">
          <div className="ap-colunas">
            <div>
              <h2>{x.iaTitulo}</h2>
              <p className="ap-lead">{x.iaTexto}</p>
              <ul className="ap-lista">
                {x.iaPontos.map((ponto) => (
                  <li key={ponto}>{ponto}</li>
                ))}
              </ul>
            </div>
            <div>
              <h2>{x.dadosTitulo}</h2>
              <ul className="ap-lista">
                {x.dadosPontos.map((ponto) => (
                  <li key={ponto}>{ponto}</li>
                ))}
              </ul>
            </div>
          </div>
        </section>

        <section id="planos" className="ap-secao">
          <h2>{x.planosTitulo}</h2>
          <p className="ap-lead">{x.planosTexto}</p>
          <p className="ap-publico">{x.planosPublico}</p>
          <div className="ap-periodos" role="radiogroup" aria-label={x.planosTitulo}>
            {PERIODOS.map((p) => (
              <button key={p} type="button" role="radio" aria-checked={periodo === p} className={periodo === p ? "ativo" : ""} onClick={() => setPeriodo(p)}>
                {x.periodos[p]}
              </button>
            ))}
          </div>
          <div className="ap-planos">
            {PLANOS.map((id) => {
              const plano = x.planos[id];
              const pct = desconto(id, periodo);
              return (
                <article key={id} className={`ap-plano${id === "pro" ? " ap-plano-destaque" : ""}`}>
                  {id === "pro" && <p className="ap-fita">{x.maisEscolhido}</p>}
                  <h3>{plano.nome}</h3>
                  <p className="ap-pequeno">{plano.resumo}</p>
                  <p className="ap-preco">
                    <strong>{reais(PRECOS[id][periodo], locale)}</strong>
                    <span>{x.porMes}</span>
                  </p>
                  <p className="ap-pequeno">
                    {periodo === "mensal" ? x.cobradoMensal : preencher(x.cobrado, { total: reais(total(id, periodo), locale), meses: MESES[periodo] })}
                    {pct > 0 && <span className="ap-economia">{preencher(x.economia, { n: pct })}</span>}
                  </p>
                  <a className={`ap-botao${id === "pro" ? "" : " ap-botao-contorno"}`} href={CADASTRO}>
                    {preencher(x.escolher, { plano: plano.nome })}
                  </a>
                  <ul className="ap-itens">
                    {plano.itens.map((item) => (
                      <li key={item}>{item}</li>
                    ))}
                  </ul>
                </article>
              );
            })}
          </div>
          <p className="ap-pequeno ap-centro">{x.semCartao}</p>
        </section>

        <section id="duvidas" className="ap-secao">
          <h2>{x.duvidasTitulo}</h2>
          <div className="ap-duvidas">
            {x.duvidas.map((d) => (
              <details key={d.p}>
                <summary>{d.p}</summary>
                <p>{d.r}</p>
              </details>
            ))}
          </div>
        </section>

        <section className="ap-final">
          <h2>{x.finalTitulo}</h2>
          <a className="ap-botao ap-botao-grande" href={CADASTRO}>
            {x.testar}
          </a>
          <p className="ap-pequeno">{x.semCartao}</p>
        </section>
      </main>

      <footer className="ap-rodape">
        <span>
          © {new Date().getFullYear()} {t("app.name")}
        </span>
        <span>
          <Link to="/termos">{x.rodapeTermos}</Link> · <Link to="/privacidade">{x.rodapePrivacidade}</Link>
        </span>
      </footer>
    </div>
  );
}
