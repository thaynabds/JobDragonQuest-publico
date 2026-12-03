package dev.jobdragon.sources.collect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Board do Greenhouse grande demais para vir com as descrições numa resposta só (caso da Cloudflare): a coleta não pode
 * falhar. Cai na lista leve e busca a descrição só das vagas que interessam.
 */
class GreenhouseBoardGrandeTest {

    private static final URI COMPLETA = URI.create("https://boards-api.greenhouse.io/v1/boards/cloudflare/jobs?content=true");
    private static final URI LEVE = URI.create("https://boards-api.greenhouse.io/v1/boards/cloudflare/jobs");
    private static final URI DETALHE = URI.create("https://boards-api.greenhouse.io/v1/boards/cloudflare/jobs/123");

    private static byte[] json(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void boardAcimaDoLimiteCaiNaListaLeveSemFalhar() {
        BoundedHttpFetcher fetcher = mock(BoundedHttpFetcher.class);
        when(fetcher.get(COMPLETA)).thenThrow(new RespostaGrandeDemaisException());
        when(fetcher.get(LEVE)).thenReturn(json("""
                {"jobs":[{"id":123,"title":"Software Engineer Intern","absolute_url":"https://boards.greenhouse.io/cloudflare/jobs/123",
                          "location":{"name":"Remote"}}]}"""));

        List<CollectedJob> jobs = new GreenhouseClient(fetcher).fetch("cloudflare");

        assertThat(jobs).singleElement().satisfies(job -> {
            assertThat(job.externalId()).isEqualTo("123");
            assertThat(job.title()).isEqualTo("Software Engineer Intern");
            assertThat(job.description()).isNull();
        });
    }

    @Test
    void boardNormalContinuaNumaRequisicaoSo() {
        BoundedHttpFetcher fetcher = mock(BoundedHttpFetcher.class);
        when(fetcher.get(COMPLETA)).thenReturn(json("""
                {"jobs":[{"id":1,"title":"Dev Java","absolute_url":"https://boards.greenhouse.io/cloudflare/jobs/1","content":"&lt;p&gt;Java&lt;/p&gt;"}]}"""));

        assertThat(new GreenhouseClient(fetcher).fetch("cloudflare")).singleElement()
                .satisfies(job -> assertThat(job.description()).isEqualTo("Java"));
        verify(fetcher, never()).get(LEVE);
    }

    @Test
    void descricaoVemDoDetalheDaVaga() {
        BoundedHttpFetcher fetcher = mock(BoundedHttpFetcher.class);
        when(fetcher.get(DETALHE)).thenReturn(json("{\"id\":123,\"content\":\"&lt;p&gt;Java e Spring&lt;/p&gt;\"}"));
        CollectedJob semDescricao = new CollectedJob("123", "Dev", "https://boards.greenhouse.io/cloudflare/jobs/123", null, null, null, null);

        assertThat(new GreenhouseClient(fetcher).describe("cloudflare", semDescricao).description()).isEqualTo("Java e Spring");
    }

    @Test
    void detalheQueFalhaOuIdEstranhoDevolveAVagaComoEstava() {
        BoundedHttpFetcher fetcher = mock(BoundedHttpFetcher.class);
        when(fetcher.get(DETALHE)).thenThrow(new CollectionException("O ATS respondeu com status 500"));
        GreenhouseClient client = new GreenhouseClient(fetcher);
        CollectedJob vaga = new CollectedJob("123", "Dev", "https://x", null, null, null, null);
        assertThat(client.describe("cloudflare", vaga)).isSameAs(vaga);

        // Id que não é número nunca vira caminho de URL (nada de "../" nem outro board).
        BoundedHttpFetcher outro = mock(BoundedHttpFetcher.class);
        CollectedJob estranha = new CollectedJob("../../secrets", "Dev", "https://x", null, null, null, null);
        assertThat(new GreenhouseClient(outro).describe("cloudflare", estranha)).isSameAs(estranha);
        verify(outro, never()).get(any());
    }
}
