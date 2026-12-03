package dev.jobdragon.sources.collect;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import dev.jobdragon.sources.SourceKind;
import tools.jackson.databind.JsonNode;

/**
 * Job Board API pública do Greenhouse: {@code GET boards-api.greenhouse.io/v1/boards/{board}/jobs?content=true}. Board
 * grande demais para vir com as descrições numa resposta só (passa do limite de leitura) cai na lista leve, sem
 * {@code content}, e a descrição de cada vaga que passar no filtro por título vem depois em {@code /jobs/{id}}.
 */
@Component
public class GreenhouseClient implements AtsClient {

    private final BoundedHttpFetcher fetcher;

    public GreenhouseClient(BoundedHttpFetcher fetcher) {
        this.fetcher = fetcher;
    }

    @Override
    public SourceKind kind() {
        return SourceKind.GREENHOUSE;
    }

    @Override
    public List<CollectedJob> fetch(String identifier) {
        String base = "https://boards-api.greenhouse.io/v1/boards/" + AtsPaths.segment(identifier) + "/jobs";
        try {
            return parse(fetcher.get(URI.create(base + "?content=true")));
        } catch (RespostaGrandeDemaisException ex) {
            return parse(fetcher.get(URI.create(base)));
        }
    }

    @Override
    public CollectedJob describe(String identifier, CollectedJob job) {
        if (job.description() != null || job.externalId() == null || !job.externalId().matches("\\d{1,20}")) {
            return job;
        }
        try {
            JsonNode detail = AtsParsing.read(fetcher.get(URI.create("https://boards-api.greenhouse.io/v1/boards/"
                    + AtsPaths.segment(identifier) + "/jobs/" + job.externalId())));
            String content = AtsParsing.plain(AtsParsing.text(detail, "content"));
            return content == null ? job
                    : new CollectedJob(job.externalId(), job.title(), job.url(), job.location(), job.country(), job.workMode(), content);
        } catch (CollectionException ex) {
            // Sem a descrição a vaga ainda serve (título, local e link): a coleta segue com as outras.
            return job;
        }
    }

    static List<CollectedJob> parse(byte[] body) {
        JsonNode jobs = AtsParsing.read(body).path("jobs");
        if (!jobs.isArray()) {
            throw new CollectionException("Resposta do Greenhouse sem a lista de vagas");
        }
        List<CollectedJob> result = new ArrayList<>();
        for (JsonNode job : jobs) {
            if (result.size() >= AtsParsing.MAX_JOBS) {
                break;
            }
            String title = AtsParsing.text(job, "title");
            String url = AtsParsing.text(job, "absolute_url");
            if (title == null || url == null) {
                continue;
            }
            String location = AtsParsing.text(job.path("location"), "name");
            result.add(new CollectedJob(AtsParsing.text(job, "id"), AtsParsing.limit(title, 200), url,
                    AtsParsing.limit(location, 200), null, AtsParsing.workMode(null, null, location),
                    AtsParsing.plain(AtsParsing.text(job, "content"))));
        }
        return result;
    }
}
