import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { useNavigate } from "react-router";

import { useI18n } from "../i18n/I18nContext";
import { gravarRegistro, lerRegistro, passosDo, precisaMostrar, rotulosDo } from "./guia";

interface GuiaValor {
  /** Abre o tutorial do começo, a qualquer momento (botão permanente no menu e na Ajuda). */
  iniciar: () => void;
}

const GuiaContext = createContext<GuiaValor>({ iniciar: () => undefined });

export function useGuia(): GuiaValor {
  return useContext(GuiaContext);
}

/** Decide ao abrir a área logada se o tutorial aparece; depois registra este acesso. */
export function GuiaProvider({ children }: { children: ReactNode }) {
  const { locale } = useI18n();
  const navigate = useNavigate();
  const [aberto, setAberto] = useState(false);
  const [passo, setPasso] = useState(0);
  const decidiu = useRef(false);

  // Roda uma vez por abertura da área logada (o StrictMode monta duas vezes: a guarda evita registrar duas vezes).
  useEffect(() => {
    if (decidiu.current) return;
    decidiu.current = true;
    const agora = Date.now();
    const mostrar = precisaMostrar(lerRegistro(), agora);
    gravarRegistro(agora);
    if (mostrar) {
      setPasso(0);
      setAberto(true);
    }
  }, []);

  const iniciar = useCallback(() => {
    setPasso(0);
    setAberto(true);
  }, []);

  const fechar = useCallback(() => {
    setAberto(false);
  }, []);

  const valor = useMemo(() => ({ iniciar }), [iniciar]);
  const passos = passosDo(locale);
  const rotulos = rotulosDo(locale);
  const atual = passos[passo];

  return (
    <GuiaContext.Provider value={valor}>
      {children}
      {aberto && atual && (
        <GuiaOverlay
          passo={passo}
          total={passos.length}
          titulo={atual.titulo}
          texto={atual.texto}
          rotulos={rotulos}
          onAnterior={() => setPasso((p) => Math.max(0, p - 1))}
          onProximo={() => {
            if (passo >= passos.length - 1) {
              fechar();
              return;
            }
            const proximo = passos[passo + 1];
            setPasso(passo + 1);
            if (proximo && proximo.rota !== passos[passo]?.rota) navigate(proximo.rota);
          }}
          onIrParaTela={() => navigate(atual.rota)}
          onPular={fechar}
        />
      )}
    </GuiaContext.Provider>
  );
}

interface OverlayProps {
  passo: number;
  total: number;
  titulo: string;
  texto: string;
  rotulos: ReturnType<typeof rotulosDo>;
  onAnterior: () => void;
  onProximo: () => void;
  onIrParaTela: () => void;
  onPular: () => void;
}

function GuiaOverlay({ passo, total, titulo, texto, rotulos, onAnterior, onProximo, onIrParaTela, onPular }: OverlayProps) {
  const primario = useRef<HTMLButtonElement>(null);
  const ultimo = passo === total - 1;

  // Foco no botão principal a cada passo, para o teclado e o leitor de tela acompanharem.
  useEffect(() => {
    primario.current?.focus();
  }, [passo]);

  // Esc pula o tutorial, como o botão "Pular".
  useEffect(() => {
    const aoApertar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") onPular();
    };
    window.addEventListener("keydown", aoApertar);
    return () => window.removeEventListener("keydown", aoApertar);
  }, [onPular]);

  return (
    <div className="guia-fundo">
      <div className="guia-caixa" role="dialog" aria-modal="true" aria-label={rotulos.dialogo} aria-describedby="guia-texto">
        <p className="guia-progresso">{rotulos.passo} {passo + 1} {rotulos.de} {total}</p>
        <h2 className="guia-titulo">{titulo}</h2>
        <p id="guia-texto">{texto}</p>
        <div className="guia-acoes">
          <button type="button" className="btn btn-ghost" onClick={onPular}>{rotulos.pular}</button>
          <button type="button" className="btn btn-ghost" onClick={onIrParaTela}>{rotulos.irParaTela}</button>
        </div>
        <div className="guia-acoes">
          <button type="button" className="btn btn-ghost" onClick={onAnterior} disabled={passo === 0}>{rotulos.anterior}</button>
          <button type="button" className="btn btn-primary" onClick={onProximo} ref={primario}>{ultimo ? rotulos.concluir : rotulos.proximo}</button>
        </div>
      </div>
    </div>
  );
}
