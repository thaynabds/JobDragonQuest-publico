// Chuva de confete e brilho para comemorar (ex.: quem cancelou porque arrumou emprego). Canvas puro, sem biblioteca.
// Quem pede menos movimento no sistema (prefers-reduced-motion) não vê animação: só a mensagem.
import { useEffect, useRef } from "react";

const CORES = ["#ff4d6d", "#ffb703", "#06d6a0", "#118ab2", "#8338ec", "#ff006e", "#ffd60a"];

interface Peca {
  x: number;
  y: number;
  vx: number;
  vy: number;
  giro: number;
  vgiro: number;
  tam: number;
  cor: string;
  brilho: boolean;
}

export function Confete({ duracaoMs = 4500 }: { duracaoMs?: number }) {
  const ref = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = ref.current;
    const ctx = canvas?.getContext?.("2d");
    const calmo = typeof window.matchMedia === "function" && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (!canvas || !ctx || calmo) return;
    const ajustar = () => {
      canvas.width = window.innerWidth;
      canvas.height = window.innerHeight;
    };
    ajustar();
    window.addEventListener("resize", ajustar);
    const pecas: Peca[] = Array.from({ length: 180 }, (_, i) => ({
      x: canvas.width / 2 + (Math.random() - 0.5) * canvas.width * 0.3,
      y: canvas.height * 0.35,
      vx: (Math.random() - 0.5) * 14,
      vy: -Math.random() * 14 - 4,
      giro: Math.random() * Math.PI,
      vgiro: (Math.random() - 0.5) * 0.3,
      tam: 6 + Math.random() * 7,
      cor: CORES[i % CORES.length] ?? "#ffd60a",
      brilho: i % 5 === 0,
    }));
    const inicio = performance.now();
    let quadro = 0;
    const desenhar = (agora: number) => {
      const passado = agora - inicio;
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      ctx.globalAlpha = passado > duracaoMs - 800 ? Math.max(0, (duracaoMs - passado) / 800) : 1;
      for (const p of pecas) {
        p.vy += 0.25;
        p.vx *= 0.99;
        p.x += p.vx;
        p.y += p.vy;
        p.giro += p.vgiro;
        ctx.save();
        ctx.translate(p.x, p.y);
        ctx.rotate(p.giro);
        ctx.fillStyle = p.cor;
        if (p.brilho) {
          // Estrelinha de brilho: dois losangos cruzados que piscam.
          const s = p.tam * (0.6 + 0.4 * Math.abs(Math.sin(agora / 120 + p.x)));
          ctx.beginPath();
          ctx.moveTo(0, -s);
          ctx.lineTo(s / 4, 0);
          ctx.lineTo(0, s);
          ctx.lineTo(-s / 4, 0);
          ctx.closePath();
          ctx.moveTo(-s, 0);
          ctx.lineTo(0, s / 4);
          ctx.lineTo(s, 0);
          ctx.lineTo(0, -s / 4);
          ctx.closePath();
          ctx.fill();
        } else {
          ctx.fillRect(-p.tam / 2, -p.tam / 4, p.tam, p.tam / 2);
        }
        ctx.restore();
      }
      if (passado < duracaoMs) quadro = requestAnimationFrame(desenhar);
      else ctx.clearRect(0, 0, canvas.width, canvas.height);
    };
    quadro = requestAnimationFrame(desenhar);
    return () => {
      cancelAnimationFrame(quadro);
      window.removeEventListener("resize", ajustar);
    };
  }, [duracaoMs]);

  return <canvas ref={ref} className="jd-confete" aria-hidden="true" />;
}
