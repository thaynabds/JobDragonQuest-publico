// Termos de Uso e Política de Privacidade (públicas, sem login). Os dados de quem responde pelo serviço vêm do servidor.
import { useEffect, useState } from "react";
import { Link } from "react-router";

import { request } from "../../api/client";
import { LanguageSelect } from "../../components/LanguageSelect";
import { useI18n } from "../../i18n/I18nContext";
import { textosLegais } from "./textos";

export interface DadosLegais {
  nome: string | null;
  documento: string | null;
  email: string | null;
  cidade: string | null;
  versao: string;
}

export function useDadosLegais(): DadosLegais | null {
  const [dados, setDados] = useState<DadosLegais | null>(null);
  useEffect(() => {
    let vivo = true;
    request<DadosLegais>("/api/v1/publico/legal", { anonymous: true })
      .then((r) => vivo && setDados(r.data))
      .catch(() => vivo && setDados({ nome: null, documento: null, email: null, cidade: null, versao: "" }));
    return () => {
      vivo = false;
    };
  }, []);
  return dados;
}

/** Troca os marcadores por texto puro (React escapa tudo: nada vira HTML). */
function preencher(texto: string, d: DadosLegais | null): string {
  const responsavel = d?.nome ? `${d.nome}${d.documento ? ` (${d.documento})` : ""}` : "o responsável pelo Job Dragon";
  return texto
    .replaceAll("{responsavel}", responsavel)
    .replaceAll("{contato}", d?.email ?? "o canal Falar com a equipe")
    .replaceAll("{cidade}", d?.cidade ?? "Brasil")
    .replaceAll("{versao}", d?.versao ?? "");
}

function Pagina({ tipo }: { tipo: "termos" | "privacidade" }) {
  const { locale } = useI18n();
  const dados = useDadosLegais();
  const textos = textosLegais(locale);
  const doc = textos[tipo];
  return (
    <main className="legal">
      <p>
        <Link to="/">Job Dragon</Link>
      </p>
      <LanguageSelect />
      <h1>{doc.titulo}</h1>
      <p className="muted small">{preencher(doc.atualizado, dados)}</p>
      {doc.secoes.map((secao) => (
        <section key={secao.titulo}>
          <h2>{secao.titulo}</h2>
          {secao.paragrafos.map((p) => (
            <p key={p}>{preencher(p, dados)}</p>
          ))}
        </section>
      ))}
      <p className="small legal-links">
        <Link to="/termos">{textos.termos.titulo}</Link>
        <Link to="/privacidade">{textos.privacidade.titulo}</Link>
      </p>
    </main>
  );
}

export function TermosPage() {
  return <Pagina tipo="termos" />;
}

export function PrivacidadePage() {
  return <Pagina tipo="privacidade" />;
}
