import { Card } from "../components/ui";
import { useI18n } from "../i18n/I18nContext";
import { tutorialDo, type Parte } from "../tutorial/conteudo";

/** Fluxo visual: cada etapa é uma caixa, e a seta fica entre elas. Quebra em linhas no celular. */
function Fluxo({ etapas }: { etapas: string[] }) {
  return (
    <ol className="fluxo" aria-label={etapas.join(" → ")}>
      {etapas.map((etapa, i) => (
        <li key={etapa} className="fluxo-item">
          <span className="fluxo-no">{etapa}</span>
          {i < etapas.length - 1 && <span className="fluxo-seta" aria-hidden="true">→</span>}
        </li>
      ))}
    </ol>
  );
}

function ParteTutorial({ parte }: { parte: Parte }) {
  return (
    <Card title={parte.titulo}>
      <p>{parte.intro}</p>
      <Fluxo etapas={parte.fluxo} />
      <ol className="passos">
        {parte.passos.map((passo) => (
          <li key={passo.titulo}>
            <strong>{passo.titulo}.</strong> {passo.texto}
            {passo.codigo && <pre className="codigo"><code>{passo.codigo}</code></pre>}
          </li>
        ))}
      </ol>
      <p className="notice notice-info">{parte.aviso}</p>
    </Card>
  );
}

export function TutorialPage() {
  const { locale } = useI18n();
  const tutorial = tutorialDo(locale);
  return (
    <>
      <div className="page-header"><h1>{tutorial.titulo}</h1></div>
      <p className="muted">{tutorial.intro}</p>
      <Card title="→">
        <Fluxo etapas={tutorial.visao} />
      </Card>
      {tutorial.partes.map((parte) => (
        <ParteTutorial key={parte.id} parte={parte} />
      ))}
    </>
  );
}
