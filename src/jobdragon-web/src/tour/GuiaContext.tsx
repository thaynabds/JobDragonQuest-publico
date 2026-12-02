import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from "react";
import { useLocation, useNavigate } from "react-router";

import { useI18n } from "../i18n/I18nContext";
import { gravarRegistro, lerRegistro, passosDo, precisaMostrar, rotulosDo, type PassoGuia } from "./guia";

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
  const { pathname } = useLocation();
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

  const passos = passosDo(locale);
  const rotulos = rotulosDo(locale);
  const atual = passos[passo];

  // Vai ao passo e leva a pessoa até a tela dele, se ela estiver em outra.
  const irPara = useCallback(
    (indice: number) => {
      const destino = passos[indice];
      if (!destino) return;
      setPasso(indice);
      if (destino.rota !== pathname) navigate(destino.rota);
    },
    [navigate, passos, pathname],
  );

  const valor = useMemo(() => ({ iniciar }), [iniciar]);

  return (
    <GuiaContext.Provider value={valor}>
      {children}
      {aberto && atual && (
        <GuiaOverlay
          passo={passo}
          total={passos.length}
          passoAtual={atual}
          rotulos={rotulos}
          onAnterior={() => irPara(Math.max(0, passo - 1))}
          onProximo={() => {
            if (passo >= passos.length - 1) {
              fechar();
              return;
            }
            irPara(passo + 1);
          }}
          onPular={fechar}
        />
      )}
    </GuiaContext.Provider>
  );
}

interface OverlayProps {
  passo: number;
  total: number;
  passoAtual: PassoGuia;
  rotulos: ReturnType<typeof rotulosDo>;
  onAnterior: () => void;
  onProximo: () => void;
  onPular: () => void;
}

const TENTATIVAS_DE_ACHAR = 20;
const INTERVALO_DE_ACHAR_MS = 250;
const FOLGA_DO_DESTAQUE = 6;

function buscarAlvo(alvo: string): HTMLElement | null {
  return document.querySelector<HTMLElement>(`[data-tour="${alvo}"]`);
}

/**
 * Destaca o elemento real da tela (com a instrução ao lado) e deixa a pessoa usar a tela por baixo.
 * Quando o elemento ainda não apareceu (a tela está carregando), procura por alguns segundos antes de desistir.
 */
function GuiaOverlay({ passo, total, passoAtual, rotulos, onAnterior, onProximo, onPular }: OverlayProps) {
  const primario = useRef<HTMLButtonElement>(null);
  const [retangulo, setRetangulo] = useState<DOMRect | null>(null);
  const alvo = passoAtual.alvo;
  const ultimo = passo === total - 1;

  // Procura o elemento do passo e acompanha a rolagem e o tamanho da janela enquanto o passo estiver aberto.
  useEffect(() => {
    setRetangulo(null);
    if (!alvo) return;
    let tentativas = 0;
    let temporizador: number | undefined;
    let cancelado = false;
    const medir = (rolar: boolean): boolean => {
      const el = buscarAlvo(alvo);
      if (!el) return false;
      // Rolagem até o elemento; o teste de ambiente sem layout (jsdom) não tem scrollIntoView.
      if (rolar && typeof el.scrollIntoView === "function") el.scrollIntoView({ block: "center" });
      setRetangulo(el.getBoundingClientRect());
      return true;
    };
    const procurar = () => {
      if (cancelado) return;
      if (medir(true)) return;
      tentativas += 1;
      if (tentativas < TENTATIVAS_DE_ACHAR) temporizador = window.setTimeout(procurar, INTERVALO_DE_ACHAR_MS);
    };
    const atualizar = () => {
      if (!cancelado) medir(false);
    };
    procurar();
    window.addEventListener("resize", atualizar);
    window.addEventListener("scroll", atualizar, true);
    return () => {
      cancelado = true;
      window.clearTimeout(temporizador);
      window.removeEventListener("resize", atualizar);
      window.removeEventListener("scroll", atualizar, true);
    };
  }, [alvo, passo]);

  // Foco no botão principal a cada passo, sem rolar a página (o destaque já cuida da posição).
  useEffect(() => {
    primario.current?.focus({ preventScroll: true });
  }, [passo]);

  // Esc pula o tutorial, como o botão "Pular".
  useEffect(() => {
    const aoApertar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") onPular();
    };
    window.addEventListener("keydown", aoApertar);
    return () => window.removeEventListener("keydown", aoApertar);
  }, [onPular]);

  const destacado = retangulo !== null;
  return (
    <>
      {destacado && (
        <div
          className="guia-destaque"
          aria-hidden="true"
          style={{
            top: retangulo.top - FOLGA_DO_DESTAQUE,
            left: retangulo.left - FOLGA_DO_DESTAQUE,
            width: retangulo.width + FOLGA_DO_DESTAQUE * 2,
            height: retangulo.height + FOLGA_DO_DESTAQUE * 2,
          }}
        />
      )}
      <div className={destacado ? "guia-camada guia-camada-vazada" : "guia-camada"}>
        <div className="guia-caixa" role="dialog" aria-modal={destacado ? "false" : "true"} aria-label={rotulos.dialogo} aria-describedby="guia-texto">
          <p className="guia-progresso">{rotulos.passo} {passo + 1} {rotulos.de} {total}</p>
          <h2 className="guia-titulo">{passoAtual.titulo}</h2>
          <p id="guia-texto">{passoAtual.texto}</p>
          <div className="guia-acoes">
            <button type="button" className="btn btn-ghost" onClick={onPular}>{rotulos.pular}</button>
          </div>
          <div className="guia-acoes">
            <button type="button" className="btn btn-ghost" onClick={onAnterior} disabled={passo === 0}>{rotulos.anterior}</button>
            <button type="button" className="btn btn-primary" onClick={onProximo} ref={primario}>{ultimo ? rotulos.concluir : rotulos.proximo}</button>
          </div>
        </div>
      </div>
    </>
  );
}
