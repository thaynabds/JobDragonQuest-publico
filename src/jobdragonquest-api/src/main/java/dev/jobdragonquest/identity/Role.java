package dev.jobdragonquest.identity;

/**
 * Papéis em ordem crescente de poder (#263). {@code OWNER} é o "Acesso Total" do painel. Toda conta da equipe também é
 * uma conta de usuário comum: o papel só acrescenta o que ela pode administrar.
 */
public enum Role {
    USER,
    SUPPORT,
    ADMIN,
    OWNER;

    /** Verdadeiro quando este papel tem pelo menos o poder de {@code minimum}. */
    public boolean atLeast(Role minimum) {
        return ordinal() >= minimum.ordinal();
    }

    /** Verdadeiro quando este papel tem mais poder que {@code other}. */
    public boolean above(Role other) {
        return ordinal() > other.ordinal();
    }
}
