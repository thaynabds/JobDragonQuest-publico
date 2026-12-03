package dev.jobdragon.sources;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import dev.jobdragon.sources.collect.AtsClient;
import dev.jobdragon.sources.collect.CollectedJob;

/** A coleta completa descrições só das vagas filtradas e com teto de pedidos por coleta. */
class DescreverVagasTest {

    private static CollectedJob vaga(int i, String descricao) {
        return new CollectedJob(String.valueOf(i), "Dev " + i, "https://x/" + i, null, null, null, descricao);
    }

    /** Cliente de teste que conta quantas descrições pediram. */
    private static final class Contador implements AtsClient {
        final List<String> pedidos = new ArrayList<>();

        @Override
        public SourceKind kind() {
            return SourceKind.GREENHOUSE;
        }

        @Override
        public List<CollectedJob> fetch(String identifier) {
            return List.of();
        }

        @Override
        public CollectedJob describe(String identifier, CollectedJob job) {
            pedidos.add(job.externalId());
            return new CollectedJob(job.externalId(), job.title(), job.url(), null, null, null, "descrição " + job.externalId());
        }
    }

    @Test
    void completaSoQuemNaoTemDescricaoENaoPassaDoTeto() {
        Contador cliente = new Contador();
        List<CollectedJob> vagas = new ArrayList<>(List.of(vaga(0, "já tem")));
        IntStream.rangeClosed(1, SourceCollector.MAX_JOBS_PER_RUN + 5).forEach(i -> vagas.add(vaga(i, null)));

        List<CollectedJob> resultado = SourceCollector.describeMissing(cliente, "acme", vagas);

        assertThat(resultado).hasSize(vagas.size());
        assertThat(resultado.getFirst().description()).isEqualTo("já tem");
        assertThat(cliente.pedidos).hasSize(SourceCollector.MAX_JOBS_PER_RUN).doesNotContain("0");
        assertThat(resultado.get(1).description()).isEqualTo("descrição 1");
        assertThat(resultado.getLast().description()).isNull();
    }

    @Test
    void clienteSemDescricaoMantemAVaga() {
        AtsClient semDescricao = new AtsClient() {
            @Override
            public SourceKind kind() {
                return SourceKind.LEVER;
            }

            @Override
            public List<CollectedJob> fetch(String identifier) {
                return List.of();
            }
        };
        CollectedJob v = vaga(1, null);
        assertThat(SourceCollector.describeMissing(semDescricao, "acme", List.of(v))).containsExactly(v);
    }
}
