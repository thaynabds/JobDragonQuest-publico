// Página do checkout internacional (/pagar?_ptxn=txn_…). É o "link de pagamento padrão" configurado no Paddle: ele
// manda o cliente para cá com a transação, e o Paddle.js abre o checkout por cima. Nenhum dado de cartão passa por nós.
import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router";

import { request } from "../../api/client";
import { LanguageSelect } from "../../components/LanguageSelect";
import { useI18n } from "../../i18n/I18nContext";
import { carregarPaddle, transacaoValida } from "./paddle";

interface PaddlePublico {
  ativo: boolean;
  ambiente: "sandbox" | "production" | null;
  clientToken: string | null;
}

export function PagarPage() {
  const { t } = useI18n();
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
      <LanguageSelect />
      {estado === "carregando" && <p>{t("pagar.abrindo")}</p>}
      {estado === "aberto" && <p>{t("pagar.janela")}</p>}
      {estado === "concluido" && (
        <p>
          {t("pagar.recebido")} <Link to="/plano">{t("pagar.voltar")}</Link>
        </p>
      )}
      {estado === "erro" && (
        <p role="alert">
          {t("pagar.erro")} <Link to="/plano">{t("pagar.voltar")}</Link>
        </p>
      )}
    </main>
  );
}
