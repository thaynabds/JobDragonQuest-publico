// Caixa de aceite dos Termos e da Política no cadastro (#275). Só devolve a versão quando a caixa está marcada; o
// servidor confere que é a versão em vigor e recusa o cadastro sem ela.
import { useState } from "react";
import { Link } from "react-router";

import { useI18n } from "../../i18n/I18nContext";
import { useDadosLegais } from "./LegalPage";

const TEXTOS = {
  pt: { antes: "Li e aceito os ", termos: "Termos de Uso", e: " e a ", privacidade: "Política de Privacidade", depois: "." },
  en: { antes: "I have read and accept the ", termos: "Terms of Use", e: " and the ", privacidade: "Privacy Policy", depois: "." },
  es: { antes: "Leí y acepto los ", termos: "Términos de uso", e: " y la ", privacidade: "Política de privacidad", depois: "." },
};

export function AceiteCadastro({ onChange }: { onChange: (versao: string | null) => void }) {
  const { locale } = useI18n();
  const dados = useDadosLegais();
  const [marcado, setMarcado] = useState(false);
  const x = locale === "pt-BR" ? TEXTOS.pt : locale === "es" ? TEXTOS.es : TEXTOS.en;
  const versao = dados?.versao || null;
  return (
    <label className="checkbox">
      <input
        type="checkbox"
        checked={marcado}
        disabled={!versao}
        onChange={(e) => {
          setMarcado(e.target.checked);
          onChange(e.target.checked ? versao : null);
        }}
      />{" "}
      <span>
        {x.antes}
        <Link to="/termos" target="_blank" rel="noopener">
          {x.termos}
        </Link>
        {x.e}
        <Link to="/privacidade" target="_blank" rel="noopener">
          {x.privacidade}
        </Link>
        {x.depois}
      </span>
    </label>
  );
}
