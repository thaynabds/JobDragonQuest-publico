package dev.jobdragonquest.privacy;

import java.util.UUID;

/**
 * Parte do "baixar todos os meus dados" (#265). Cada módulo que guarda dados da pessoa contribui com as suas tabelas; o
 * núcleo não precisa conhecer os módulos (o código comercial também contribui, sem o núcleo depender dele).
 */
public interface ExportContributor {

    void contribute(UUID userId, ExportWriter out);
}
