package dev.jobdragonquest.identity;

/** Situação da conta (#263). Fora de {@code ACTIVE}, a conta fica em modo restrito. */
public enum AccountStatus {
    ACTIVE,
    SUSPENDED,
    BANNED
}
