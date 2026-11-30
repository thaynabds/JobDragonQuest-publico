package dev.jobdragon.assist;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.applications.ApplicationDtos.CreateApplicationRequest;
import dev.jobdragon.applications.ApplicationDtos.TransitionRequest;
import dev.jobdragon.applications.ApplicationEnums.EventSource;
import dev.jobdragon.applications.ApplicationEnums.Origin;
import dev.jobdragon.applications.ApplicationService;
import dev.jobdragon.applications.ApplicationState;
import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.error.NotFoundException;
import dev.jobdragon.jobs.JobDtos.JobResponse;
import dev.jobdragon.jobs.JobService;
import dev.jobdragon.matching.MatchResult;
import dev.jobdragon.matching.MatchingEngine;
import dev.jobdragon.profiles.ProfileService;

/**
 * Candidatura em um clique: deixa a vaga pronta para a extensão enviar (cria ou adianta a candidatura até "preparada")
 * e guarda as respostas que a pessoa digitou nos campos que a IA não soube preencher, para a próxima vaga.
 */
@Service
public class CandidaturaRapida {

    /** Etapas antes de "preparada": nelas a candidatura ainda pode ser adiantada para o envio. */
    private static final Set<ApplicationState> ANTES_DE_PREPARADA = Set.of(ApplicationState.JOB_FOUND,
            ApplicationState.JOB_ANALYZED, ApplicationState.RECOMMENDED);
    static final int MAX_RESPOSTAS_POR_PERFIL = 500;
    static final String CATEGORIA_APRENDIDA = "Aprendida na candidatura";
    /** Nunca guarda dado sensível como resposta pronta, mesmo que a pessoa tenha digitado no formulário. */
    private static final Pattern SENSIVEL = Pattern.compile(
            "senha|password|cpf|rg\\b|documento|identidade|passaporte|passport|ssn|social security|cart[aã]o|card|cvv|banco|bank|conta corrente|iban|pix",
            Pattern.CASE_INSENSITIVE);

    public record Pronta(UUID applicationId, String url, boolean jaEnviada) {
    }

    public record Resposta(String pergunta, String resposta) {
    }

    private final JobService jobs;
    private final ProfileService profiles;
    private final MatchingEngine matching;
    private final ApplicationService applications;
    private final JdbcTemplate jdbc;

    CandidaturaRapida(JobService jobs, ProfileService profiles, MatchingEngine matching, ApplicationService applications, JdbcTemplate jdbc) {
        this.jobs = jobs;
        this.profiles = profiles;
        this.matching = matching;
        this.applications = applications;
        this.jdbc = jdbc;
    }

    /** Garante uma candidatura "preparada" para a vaga, com o perfil mais compatível. Devolve o endereço para abrir. */
    public Pronta preparar(UUID userId, UUID jobId) {
        JobResponse job = jobs.get(userId, jobId);
        if (job.url() == null || job.url().isBlank()) {
            throw DomainException.badRequest("job_without_url", "Esta vaga não tem endereço para se candidatar.");
        }
        UUID applicationId = applications.existingFor(userId, jobId, null, null).orElse(null);
        if (applicationId == null) {
            UUID profileId = matching.rank(profiles.snapshots(userId), jobs.snapshot(userId, jobId)).stream()
                    .findFirst().map(MatchResult::profileId).orElseThrow(() -> new NotFoundException("Perfil"));
            applicationId = applications.create(userId, new CreateApplicationRequest(jobId, profileId, Origin.BROWSER_EXTENSION,
                    null, null, null, null, null, null, ApplicationState.PREPARED, null, null, null), null).application().id();
        }
        ApplicationState estado = applications.detail(userId, applicationId).application().state();
        if (ANTES_DE_PREPARADA.contains(estado)) {
            applications.transition(userId, applicationId, new TransitionRequest(ApplicationState.PREPARED, EventSource.MANUAL,
                    "Preparada para candidatura em um clique", java.math.BigDecimal.ONE, null, null, null));
            estado = ApplicationState.PREPARED;
        }
        return new Pronta(applicationId, job.url(), estado != ApplicationState.PREPARED && !ANTES_DE_PREPARADA.contains(estado));
    }

    /**
     * Guarda como respostas prontas do perfil da candidatura as perguntas que a pessoa respondeu à mão. Pergunta que já
     * existe (sem diferenciar maiúsculas) não é repetida; dado sensível é ignorado. Devolve quantas entraram.
     */
    @Transactional
    public int aprender(UUID userId, String url, List<Resposta> respostas) {
        UUID jobId = jobs.findIdByUrl(userId, url).orElseThrow(() -> new NotFoundException("Vaga"));
        UUID applicationId = applications.existingFor(userId, jobId, null, null).orElseThrow(() -> new NotFoundException("Candidatura"));
        UUID profileId = applications.detail(userId, applicationId).application().profileId();
        if (profileId == null) {
            return 0;
        }
        profiles.requireOwned(userId, profileId);
        Set<String> jaTem = new HashSet<>(jdbc.queryForList("select lower(question) from profile_answer where profile_id = ?", String.class, profileId));
        Integer ultima = jdbc.queryForObject("select coalesce(max(position), -1) from profile_answer where profile_id = ?", Integer.class, profileId);
        int posicao = ultima == null ? 0 : ultima + 1;
        int total = jaTem.size();
        List<Resposta> novas = new ArrayList<>();
        for (Resposta r : respostas) {
            String p = limpo(r.pergunta(), 500);
            String a = limpo(r.resposta(), 4000);
            if (p.isEmpty() || a.isEmpty() || SENSIVEL.matcher(p).find() || !jaTem.add(p.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (total + novas.size() >= MAX_RESPOSTAS_POR_PERFIL) {
                break;
            }
            novas.add(new Resposta(p, a));
        }
        for (Resposta r : novas) {
            jdbc.update("insert into profile_answer (profile_id, position, question, answer, category, updated_on) values (?, ?, ?, ?, ?, ?)",
                    profileId, posicao++, r.pergunta(), r.resposta(), CATEGORIA_APRENDIDA, LocalDate.now());
        }
        return novas.size();
    }

    private static String limpo(String texto, int max) {
        if (texto == null) {
            return "";
        }
        String s = texto.replaceAll("\\p{Cntrl}", " ").strip().replaceAll("\\s+", " ");
        return s.length() > max ? s.substring(0, max) : s;
    }
}
