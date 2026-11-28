package dev.jobdragon.common.limits;

import java.util.UUID;

/**
 * Limites de uso conferidos no servidor (#275). O núcleo chama estes pontos; quem decide é a versão hospedada (pasta
 * comercial), conforme o plano da conta. Sem implementação (espelho público, uso local), nada é limitado.
 * Cada método lança {@link dev.jobdragon.common.error.DomainException} quando o plano não permite.
 */
public interface UsageLimits {

    /** Recursos que dependem do plano. */
    enum Recurso {
        PREPARAR_ENTREVISTA,
        FAIXA_SALARIAL,
        ACOES_EM_LOTE,
        ENVIO_AUTOMATICO
    }

    /** Antes de criar um perfil; {@code atuais} é quantos a conta já tem. */
    void perfilNovo(UUID userId, long atuais);

    /** Antes de montar currículo ou carta para uma vaga: conta vagas distintas por mês. */
    void curriculoParaVaga(UUID userId, UUID jobId);

    void recurso(UUID userId, Recurso recurso);

    /** Menor intervalo, em minutos, entre duas buscas automáticas de uma fonte desta conta. */
    int frequenciaMinima(UUID userId);

    /** Se as fontes desta conta podem ser buscadas em segundo plano (conta sem plano: não). */
    boolean coletaAutomatica(UUID userId);

    UsageLimits SEM_LIMITE = new UsageLimits() {
        @Override
        public void perfilNovo(UUID userId, long atuais) {
        }

        @Override
        public void curriculoParaVaga(UUID userId, UUID jobId) {
        }

        @Override
        public void recurso(UUID userId, Recurso recurso) {
        }

        @Override
        public int frequenciaMinima(UUID userId) {
            return 0;
        }

        @Override
        public boolean coletaAutomatica(UUID userId) {
            return true;
        }
    };
}
