// Funções que rodam na página aberta da vaga. Não usam nada de fora delas, porque o Chrome as copia para a página.
// Lê os campos de texto: não envia nada e não escreve nada.
export function lerCamposDaPagina(padroes) {
  const sensiveis = padroes.map((fonte) => new RegExp(fonte));
  const normal = (texto) => String(texto ?? "").normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().replace(/[*:?]/g, "").replace(/\s+/g, " ").trim();
  const visivel = (campo) => campo.getClientRects().length > 0 && !campo.disabled && !campo.readOnly;
  const rotuloDe = (campo) => {
    const rotulo = campo.id ? document.querySelector(`label[for="${CSS.escape(campo.id)}"]`) : null;
    return [rotulo?.innerText, campo.getAttribute("aria-label"), campo.placeholder].map((texto) => (texto ?? "").trim()).find(Boolean) ?? "";
  };
  const contextoDe = (campo) => [rotuloDe(campo), campo.name, campo.id, campo.closest("label")?.innerText].filter(Boolean).join(" ");
  const seletor = "input:not([type=hidden]):not([type=password]):not([type=file]):not([type=checkbox]):not([type=radio]):not([type=submit]):not([type=button]):not([type=reset]), textarea";
  return [...document.querySelectorAll(seletor)].filter(visivel).map((campo, indice) => {
    campo.dataset.jdqIndice = String(indice);
    const contexto = contextoDe(campo);
    return {
      indice,
      rotulo: rotuloDe(campo),
      contexto,
      tipo: campo.tagName === "TEXTAREA" ? "textarea" : campo.type,
      vazio: campo.value === "",
      sensivel: sensiveis.some((padrao) => padrao.test(normal(contexto))),
    };
  });
}

export function aplicarPreenchimento(atribuicoes) {
  let total = 0;
  for (const { indice, valor } of atribuicoes) {
    const campo = document.querySelector(`[data-jdq-indice="${indice}"]`);
    if (!campo || campo.value !== "") continue;
    const descritor = Object.getOwnPropertyDescriptor(Object.getPrototypeOf(campo), "value");
    if (!descritor || !descritor.set) continue;
    descritor.set.call(campo, valor);
    campo.dispatchEvent(new Event("input", { bubbles: true }));
    campo.dispatchEvent(new Event("change", { bubbles: true }));
    total += 1;
  }
  return total;
}

// Detecta CAPTCHA: se houver, a extensão para e a pessoa envia.
export function detectarCaptcha() {
  return document.querySelector('iframe[src*="recaptcha"], iframe[src*="hcaptcha"], iframe[src*="turnstile"], .g-recaptcha, .h-captcha, .cf-turnstile, [data-sitekey]') !== null;
}

// Marca um único botão de envio da página. Se houver zero ou mais de um candidato, não marca nada.
export function marcarBotaoEnviar() {
  const padrao = /enviar|candidatar|candidatura|submit|apply|send/i;
  const candidatos = [...document.querySelectorAll('button[type=submit], input[type=submit], button:not([type])')]
    .filter((botao) => botao.getClientRects().length > 0 && !botao.disabled)
    .filter((botao) => padrao.test((botao.innerText || botao.value || "").trim()));
  if (candidatos.length !== 1) return false;
  candidatos[0].dataset.jdqEnviar = "1";
  return true;
}

export function clicarBotaoEnviar() {
  const botao = document.querySelector('[data-jdq-enviar="1"]');
  if (!botao) return false;
  botao.click();
  return true;
}


// Depois do envio, lê o que a pessoa digitou nos campos que a extensão deixou vazios (pergunta + resposta), para virar
// resposta pronta. Campo sensível nunca entra. Roda na página.
export function lerRespostasDigitadas(padroes) {
  const sensiveis = padroes.map((fonte) => new RegExp(fonte));
  const normal = (texto) => String(texto ?? "").normalize("NFD").replace(/\p{M}/gu, "").toLowerCase().replace(/\s+/g, " ").trim();
  const respostas = [];
  for (const campo of document.querySelectorAll("[data-jdq-indice][data-jdq-vazio='1']")) {
    const rotulo = (campo.id ? document.querySelector(`label[for="${CSS.escape(campo.id)}"]`)?.innerText : "") || campo.getAttribute("aria-label") || campo.placeholder || "";
    const valor = String(campo.value ?? "").trim();
    if (!rotulo.trim() || !valor || sensiveis.some((p) => p.test(normal(rotulo + " " + (campo.name || ""))))) continue;
    respostas.push({ pergunta: rotulo.trim().slice(0, 500), resposta: valor.slice(0, 4000) });
  }
  return respostas.slice(0, 40);
}

// Marca os campos que ficaram vazios depois do preenchimento (a pessoa vai digitar) e mostra um aviso discreto.
export function marcarVaziosEAvisar(texto) {
  for (const campo of document.querySelectorAll("[data-jdq-indice]")) {
    if (campo.value === "") campo.dataset.jdqVazio = "1";
  }
  const id = "jobdragon-aviso";
  document.getElementById(id)?.remove();
  const aviso = document.createElement("div");
  aviso.id = id;
  aviso.setAttribute("role", "status");
  aviso.textContent = texto;
  Object.assign(aviso.style, { position: "fixed", right: "16px", bottom: "16px", zIndex: "2147483647", maxWidth: "360px",
    background: "#2e1065", color: "#fff", padding: "12px 14px", borderRadius: "10px", font: "14px/1.4 system-ui, sans-serif",
    boxShadow: "0 6px 24px rgba(0,0,0,.35)" });
  document.body.appendChild(aviso);
  setTimeout(() => aviso.remove(), 20000);
}

// Avisa a extensão quando a pessoa mesma clica em enviar (para guardar o que ela digitou). Roda na página.
export function vigiarEnvioManual() {
  if (window.__jdqVigiando) return;
  window.__jdqVigiando = true;
  document.addEventListener("submit", () => chrome.runtime.sendMessage({ tipo: "jdq-enviado-pela-pessoa" }), true);
}
