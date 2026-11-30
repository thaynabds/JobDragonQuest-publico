import { describe, expect, it } from "vitest";

import { PRIVACIDADE, TERMOS } from "../legal/textos";
import { linkMercadoPago, transacaoValida } from "./paddle";

describe("pagamento no navegador", () => {
  it("só segue link do próprio Mercado Pago por HTTPS", () => {
    expect(linkMercadoPago("https://www.mercadopago.com.br/checkout/v1/redirect?pref_id=1")).toBe(true);
    expect(linkMercadoPago("https://mercadopago.com/x")).toBe(true);
    expect(linkMercadoPago("http://www.mercadopago.com.br/x")).toBe(false);
    expect(linkMercadoPago("https://mercadopago.com.br.golpe.example/x")).toBe(false);
    expect(linkMercadoPago("https://golpemercadopago.com.br/x")).toBe(false);
    expect(linkMercadoPago("javascript:alert(1)")).toBe(false);
  });

  it("só abre transação do Paddle no formato txn_", () => {
    expect(transacaoValida("txn_01hv8m0abcdef")).toBe(true);
    expect(transacaoValida(null)).toBe(false);
    expect(transacaoValida("txn_<script>")).toBe(false);
    expect(transacaoValida("sub_01hv8m0abcdef")).toBe(false);
  });

  it("Termos e Privacidade existem em português e inglês e citam direitos e reembolso", () => {
    for (const doc of [TERMOS.pt, TERMOS.en, PRIVACIDADE.pt, PRIVACIDADE.en]) {
      expect(doc.secoes.length).toBeGreaterThan(4);
    }
    const termos = JSON.stringify(TERMOS.pt);
    expect(termos).toContain("7 dias");
    expect(termos).toContain("Paddle");
    expect(termos).not.toMatch(/garant(e|imos) (emprego|contratação)/);
    expect(JSON.stringify(TERMOS.en)).toContain("Merchant of Record");
    expect(JSON.stringify(PRIVACIDADE.pt)).toContain("ANPD");
  });
});
