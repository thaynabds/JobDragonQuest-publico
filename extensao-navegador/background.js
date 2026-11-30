// Candidatura em um clique: o painel do Job Dragon abre a vaga com #jobdragon-candidatar no fim do endereço. Quando a
// página termina de carregar, a extensão preenche o formulário com o perfil e, com o envio automático ligado na conta,
// clica em enviar e registra. Sem o automático (ou com CAPTCHA, campo sensível vazio ou mais de um botão), ela só
// preenche e avisa: a pessoa revisa e envia. O que a pessoa digitar nos campos que ficaram vazios vira resposta pronta.
import { chamar, decidirPreenchimento, evidenciaDeEnvio, lerConfig, PADROES_SENSIVEIS, paginaValida, podeEnviar } from "./comum.js";
import {
  aplicarPreenchimento, clicarBotaoEnviar, detectarCaptcha, lerCamposDaPagina, lerRespostasDigitadas, marcarBotaoEnviar,
  marcarVaziosEAvisar, vigiarEnvioManual,
} from "./pagina.js";

const MARCA = "#jobdragon-candidatar";
const padroes = PADROES_SENSIVEIS.map((padrao) => padrao.source);
// Abas em que a extensão preencheu e espera a pessoa enviar: aba -> endereço da vaga (sem a marca).
const esperando = new Map();

const rodar = (tabId, func, args = []) => chrome.scripting.executeScript({ target: { tabId }, func, args }).then(([r]) => r?.result);

async function candidatar(tabId, endereco) {
  const config = await lerConfig(chrome.storage.local);
  if (!config.api || !config.token) return;
  const url = endereco.slice(0, endereco.indexOf(MARCA));
  if (!paginaValida(url)) return;
  try {
    const previa = await chamar(config, "/api/v1/assist/prefill", { url });
    const campos = await rodar(tabId, lerCamposDaPagina, [padroes]);
    const preenchidos = await rodar(tabId, aplicarPreenchimento, [decidirPreenchimento(campos, previa)]);
    const estado = await chamar(config, "/api/v1/assist/envio-automatico/estado", {}).catch(() => null);
    const automatico = estado?.ativo === true;
    if (automatico) {
      const captcha = await rodar(tabId, detectarCaptcha);
      const relidos = await rodar(tabId, lerCamposDaPagina, [padroes]);
      const pode = podeEnviar({ campos: relidos, captcha, automatico: true });
      if (pode.ok && (await rodar(tabId, marcarBotaoEnviar))) {
        await rodar(tabId, clicarBotaoEnviar);
        await chamar(config, "/api/v1/assist/submitted", { url, evidence: evidenciaDeEnvio(url, new Date(), true), automatico: true });
        await rodar(tabId, marcarVaziosEAvisar, ["Job Dragon: candidatura enviada e registrada no seu painel."]);
        return;
      }
      await rodar(tabId, marcarVaziosEAvisar, [`Job Dragon preencheu ${preenchidos} campo(s), mas não pôde enviar sozinho: ${pode.ok ? "não achei um único botão de envio" : pode.motivo} Complete e envie; as respostas que você digitar ficam salvas para as próximas vagas.`]);
    } else {
      await rodar(tabId, marcarVaziosEAvisar, [`Job Dragon preencheu ${preenchidos} campo(s) com o perfil "${previa.profileName ?? ""}". Complete o que faltar e envie; as respostas que você digitar ficam salvas para as próximas vagas.`]);
    }
    esperando.set(tabId, url);
    await rodar(tabId, vigiarEnvioManual);
  } catch (erro) {
    await rodar(tabId, marcarVaziosEAvisar, ["Job Dragon não conseguiu preencher esta página: " + erro.message]).catch(() => {});
  }
}

// A pessoa clicou em enviar na página: guarda as respostas digitadas e registra a candidatura como enviada.
chrome.runtime.onMessage.addListener((mensagem, remetente) => {
  const tabId = remetente.tab?.id;
  if (mensagem?.tipo !== "jdq-enviado-pela-pessoa" || tabId === undefined || !esperando.has(tabId)) return;
  const url = esperando.get(tabId);
  esperando.delete(tabId);
  (async () => {
    const config = await lerConfig(chrome.storage.local);
    const respostas = await rodar(tabId, lerRespostasDigitadas, [padroes]).catch(() => []);
    if (respostas?.length) await chamar(config, "/api/v1/assist/respostas-aprendidas", { url, respostas }).catch(() => {});
    await chamar(config, "/api/v1/assist/submitted", { url, evidence: evidenciaDeEnvio(url, new Date(), false), automatico: false }).catch(() => {});
  })();
});

chrome.tabs.onUpdated.addListener((tabId, info, aba) => {
  if (info.status === "complete" && aba.url && aba.url.includes(MARCA)) void candidatar(tabId, aba.url);
});
chrome.tabs.onRemoved.addListener((tabId) => esperando.delete(tabId));
