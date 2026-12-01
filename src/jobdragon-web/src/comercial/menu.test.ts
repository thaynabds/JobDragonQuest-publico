import { itensDoMenu } from "./menu";

describe("menu comercial", () => {
  it("mostra Administração só para a equipe", () => {
    expect(itensDoMenu("USER").map((i) => i.to)).toEqual(["/plano", "/equipe"]);
    for (const papel of ["SUPPORT", "ADMIN", "OWNER"]) expect(itensDoMenu(papel).map((i) => i.to)).toContain("/admin");
    expect(itensDoMenu("qualquer").map((i) => i.to)).toEqual(["/plano", "/equipe"]);
  });

  it("cada item tem um símbolo para a leitura visual", () => {
    for (const papel of ["USER", "ADMIN"]) {
      for (const item of itensDoMenu(papel)) expect(item.icone.trim(), item.to).not.toBe("");
    }
  });
});
