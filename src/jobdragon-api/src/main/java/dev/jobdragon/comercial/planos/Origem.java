package dev.jobdragon.comercial.planos;

/** De onde vem o plano da conta: Cortesia dada pela equipe ou pagamento numa provedora. */
public enum Origem {
    CORTESIA,
    PAGA,
    /** Teste grátis de toda conta nova (#275). */
    TESTE
}
