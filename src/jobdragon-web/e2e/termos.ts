import { expect, type Page } from "@playwright/test";

/** Na versão vendida o cadastro pede o aceite dos Termos (#292); no espelho público, sem a parte comercial, não há caixa. */
export async function aceitarTermosSeHouver(page: Page) {
  const aceite = page.getByRole("checkbox", { name: /li e aceito os termos de uso/i });
  if (await aceite.waitFor({ timeout: 5000 }).then(() => true, () => false)) {
    await expect(aceite).toBeEnabled();
    await aceite.check();
  }
}
