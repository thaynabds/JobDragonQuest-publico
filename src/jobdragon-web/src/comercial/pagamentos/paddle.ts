// Carrega o Paddle.js só na página de pagamento, do endereço oficial do Paddle (liberado na CSP), e abre o checkout da
// transação criada pelo servidor. O client token é público por natureza; a chave secreta nunca sai do servidor.
const PADDLE_JS = "https://cdn.paddle.com/paddle/v2/paddle.js";

interface PaddleGlobal {
  Environment: { set: (ambiente: "sandbox" | "production") => void };
  Initialize: (opcoes: { token: string; eventCallback?: (evento: { name?: string }) => void }) => void;
  Checkout: { open: (opcoes: { transactionId: string; settings?: Record<string, unknown> }) => void };
}

declare global {
  interface Window {
    Paddle?: PaddleGlobal;
  }
}

export function carregarPaddle(): Promise<PaddleGlobal> {
  if (window.Paddle) return Promise.resolve(window.Paddle);
  return new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = PADDLE_JS;
    script.async = true;
    script.onload = () => (window.Paddle ? resolve(window.Paddle) : reject(new Error("Paddle indisponível")));
    script.onerror = () => reject(new Error("Paddle indisponível"));
    document.head.appendChild(script);
  });
}

/** Transação do Paddle: só o formato txn_… passa (o valor vem da URL e pode ser adulterado). */
export function transacaoValida(valor: string | null): valor is string {
  return valor !== null && /^txn_[a-z0-9]{10,64}$/.test(valor);
}

/** Link do Mercado Pago: só https em domínios do próprio Mercado Pago (defesa extra além do servidor). */
export function linkMercadoPago(url: string): boolean {
  try {
    const u = new URL(url);
    return u.protocol === "https:" && /(^|\.)mercadopago\.com(\.br)?$/.test(u.hostname);
  } catch {
    return false;
  }
}
