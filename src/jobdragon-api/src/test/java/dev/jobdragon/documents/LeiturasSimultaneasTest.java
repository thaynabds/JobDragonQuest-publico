package dev.jobdragon.documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.Semaphore;

import org.junit.jupiter.api.Test;

import dev.jobdragon.common.error.DomainException;

/** Leituras pesadas têm vagas limitadas no servidor inteiro: muitas juntas viram "ocupado", não queda do servidor. */
class LeiturasSimultaneasTest {

    @Test
    void semVagaRespondeOcupadoELiberaAVagaMesmoComErro() {
        Semaphore vagas = new Semaphore(1);
        assertThat(DocumentText.comVaga(vagas, 0, () -> "ok")).isEqualTo("ok");
        assertThat(vagas.availablePermits()).isEqualTo(1);

        assertThatThrownBy(() -> DocumentText.comVaga(vagas, 0, () -> {
            throw new IllegalStateException("falhou");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(vagas.availablePermits()).as("vaga devolvida depois de erro").isEqualTo(1);

        vagas.acquireUninterruptibly();
        assertThatThrownBy(() -> DocumentText.comVaga(vagas, 0, () -> "não roda"))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).code()).isEqualTo("server_busy"));
    }

    @Test
    void limitesDoServidor() {
        assertThat(DocumentText.LEITURAS.availablePermits()).isEqualTo(3);
        assertThat(DocumentText.OCR.availablePermits()).isEqualTo(2);
        assertThat(DocumentText.OCR_SEGUNDOS).isEqualTo(30);
    }
}
