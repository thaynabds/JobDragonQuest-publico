// Página do checkout internacional (/pagar?_ptxn=txn_…). É o "link de pagamento padrão" configurado no Paddle: ele
// manda o cliente para cá com a transação, e o Paddle.js abre o checkout por cima. Nenhum dado de cartão passa por nós.
import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router";

import { request } from "../../api/client";
import { carregarPaddle, transacaoValida } from "./paddle";

interface PaddlePublico {
  ativo: boolean;
  ambiente: "sandbox" | "production" | null;
  clientToken: string | null;
}

export function PagarPage() {
  const [params] = useSearchParams();
  const [estado, setEstado] = useState<"carregando" | "aberto" | "concluido" | "erro">("carregando");
  const transacao = params.get("_ptxn");

  useEffect(() => {
    if (!transacaoValida(transacao)) {
      setEstado("erro");
      return;
    }
    let vivo = true;
    (async () => {
      try {
        const { data } = await request<PaddlePublico>("/api/v1/publico/pagamentos/paddle", { anonymous: true });
        if (!data.ativo || !data.clientToken || !data.ambiente) throw new Error("desligado");
        const paddle = await carregarPaddle();
        if (data.ambiente === "sandbox") paddle.Environment.set("sandbox");
        paddle.Initialize({
          token: data.clientToken,
          eventCallback: (evento) => {
            if (vivo && evento.name === "checkout.completed") setEstado("concluido");
          },
        });
        paddle.Checkout.open({ transactionId: transacao, settings: { displayMode: "overlay", allowLogout: false } });
        if (vivo) setEstado("aberto");
      } catch {
        if (vivo) setEstado("erro");
      }
    })();
    return () => {
      vivo = false;
    };
  }, [transacao]);

  return (
    <main className="legal">
      <h1>Job Dragon</h1>
      {estado === "carregando" && <p>Opening secure checkout…</p>}
      {estado === "aberto" && <p>Complete your payment in the Paddle window.</p>}
      {estado === "concluido" && (
        <p>
          Payment received. Your plan is activated as soon as Paddle confirms it. <Link to="/plano">Back to my plan</Link>
        </p>
      )}
      {estado === "erro" && (
        <p role="alert">
          The checkout could not be opened. <Link to="/plano">Back to my plan</Link>
        </p>
      )}
    </main>
  );
}
