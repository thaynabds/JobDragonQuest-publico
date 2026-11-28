package dev.jobdragon.sources;

import dev.jobdragon.common.limits.Limites;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragon.audit.AuditService;
import dev.jobdragon.common.error.DomainException;
import dev.jobdragon.common.error.NotFoundException;
import dev.jobdragon.common.text.UrlCanonicalizer;
import dev.jobdragon.profiles.ProfileService;
import dev.jobdragon.sources.SourceDtos.BulkCreateRequest;
import dev.jobdragon.sources.SourceDtos.BulkCreateResult;
import dev.jobdragon.sources.SourceDtos.BulkUpdateRequest;
import dev.jobdragon.sources.SourceDtos.CatalogEntry;
import dev.jobdragon.sources.SourceDtos.CheckRequest;
import dev.jobdragon.sources.SourceDtos.DuplicateSource;
import dev.jobdragon.sources.SourceDtos.RunResponse;
import dev.jobdragon.sources.SourceDtos.SourceInput;
import dev.jobdragon.sources.SourceDtos.SourceResponse;
import dev.jobdragon.sources.SourceDtos.UpdateSourceRequest;
import dev.jobdragon.sources.SourceKind.CollectionMode;

/**
 * Fontes vigiadas: cadastro e edição, um a um ou em lote, sempre do próprio usuário e ligadas só a perfis dele.
 */
@Service
public class SourceService {

    static final int MAX_SOURCES_PER_USER = 200;

    private final WatchedSourceRepository sources;
    private final SourceRunRepository runs;
    private final ProfileService profiles;
    private final AuditService audit;
    private final Clock clock;

    private final Limites limites;

    SourceService(WatchedSourceRepository sources, SourceRunRepository runs, ProfileService profiles, AuditService audit,
            Clock clock, Limites limites) {
        this.limites = limites;
        this.sources = sources;
        this.runs = runs;
        this.profiles = profiles;
        this.audit = audit;
        this.clock = clock;
    }

    /** O plano define a busca mais frequente possível (#275): pedir menos que isso vira o mínimo do plano. */
    private int permitida(UUID userId, int pedida) {
        return Math.min(SourceDtos.MAX_FREQUENCY, Math.max(pedida, limites.get().frequenciaMinima(userId)));
    }

    public List<CatalogEntry> catalog() {
        return Arrays.stream(SourceKind.values())
                .map(kind -> new CatalogEntry(kind, kind.label(), kind.mode(), kind.needsIdentifier()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SourceResponse> list(UUID userId, UUID profileId) {
        return sources.findByUserIdOrderByNameAsc(userId).stream()
                .filter(source -> profileId == null || source.getProfileIds().contains(profileId))
                .map(this::response)
                .toList();
    }

    @Transactional(readOnly = true)
    public SourceResponse get(UUID userId, UUID sourceId) {
        return response(load(userId, sourceId));
    }

    /**
     * Cadastra várias fontes de uma vez para os mesmos perfis. Tudo ou nada: um item inválido recusa o lote inteiro.
     * Fontes que já existem (mesmo board ou mesma URL) não são recriadas e voltam em {@code duplicates}.
     */
    @Transactional
    public BulkCreateResult createBulk(UUID userId, BulkCreateRequest request) {
        Set<UUID> profileIds = ownedProfiles(userId, request.profileIds());
        int frequency = permitida(userId, request.frequencyMinutes() == null ? SourceDtos.DEFAULT_FREQUENCY : request.frequencyMinutes());
        List<String> keywords = keywords(request.keywords());
        Instant now = clock.instant();
        if (sources.countByUserId(userId) + request.sources().size() > MAX_SOURCES_PER_USER) {
            throw DomainException.badRequest("source_limit", "Limite de " + MAX_SOURCES_PER_USER + " fontes por conta");
        }

        List<SourceResponse> created = new ArrayList<>();
        List<DuplicateSource> duplicates = new ArrayList<>();
        Map<String, Integer> seenInRequest = new HashMap<>();
        for (int index = 0; index < request.sources().size(); index++) {
            SourceInput input = request.sources().get(index);
            Target target = target(input.kind(), input.identifier(), input.url());
            Optional<WatchedSource> existing = sources.findByUserIdAndDedupKey(userId, target.dedupKey());
            if (existing.isPresent()) {
                duplicates.add(new DuplicateSource(index, existing.get().getId(), existing.get().getName()));
                continue;
            }
            Integer firstIndex = seenInRequest.putIfAbsent(target.dedupKey(), index);
            if (firstIndex != null) {
                duplicates.add(new DuplicateSource(index, null, input.name().strip()));
                continue;
            }
            WatchedSource source = new WatchedSource(userId, input.kind(), target.dedupKey(), now);
            source.configure(input.name().strip(), target.identifier(), target.url(), frequency, keywords, now);
            source.replaceProfiles(profileIds, now);
            sources.save(source);
            created.add(response(source));
        }
        sources.flush();
        audit.record(userId, "source.bulk_created", "source", null,
                created.size() + " criada(s), " + duplicates.size() + " duplicada(s)");
        return new BulkCreateResult(created, duplicates);
    }

    @Transactional
    public SourceResponse update(UUID userId, UUID sourceId, UpdateSourceRequest request) {
        WatchedSource source = load(userId, sourceId);
        if (request.version() != source.getVersion()) {
            throw DomainException.conflict("stale_version", "A fonte mudou desde que foi aberta. Recarregue antes de salvar.");
        }
        Target target = target(source.getKind(), request.identifier(), request.url());
        sources.findByUserIdAndDedupKey(userId, target.dedupKey())
                .filter(other -> !other.getId().equals(sourceId))
                .ifPresent(other -> {
                    throw DomainException.conflict("source_duplicate", "Outra fonte já vigia este endereço: " + other.getName());
                });
        Instant now = clock.instant();
        Set<UUID> profileIds = ownedProfiles(userId, request.profileIds());
        int frequencia = permitida(userId, request.frequencyMinutes());
        source.configure(request.name().strip(), target.identifier(), target.url(), frequencia,
                keywords(request.keywords()), now);
        source.updateDedupKey(target.dedupKey());
        source.replaceProfiles(profileIds, now);
        source.changeFrequency(frequencia, now);
        source.enable(request.enabled(), now);
        sources.flush();
        audit.record(userId, "source.updated", "source", sourceId, null);
        return response(source);
    }

    /** Aplica a mesma mudança a várias fontes. Id desconhecido ou de outro usuário recusa o lote inteiro (404). */
    @Transactional
    public List<SourceResponse> updateBulk(UUID userId, BulkUpdateRequest request) {
        boolean replace = request.setProfileIds() != null;
        boolean incremental = request.addProfileIds() != null || request.removeProfileIds() != null;
        if (replace && incremental) {
            throw DomainException.badRequest("conflicting_profile_change",
                    "Use setProfileIds sozinho, ou addProfileIds/removeProfileIds");
        }
        if (request.enabled() == null && request.frequencyMinutes() == null && !replace && !incremental) {
            throw DomainException.badRequest("empty_bulk_update", "Nada para alterar");
        }
        List<WatchedSource> selected = sources.findByUserIdAndIdIn(userId, request.sourceIds());
        if (selected.size() != request.sourceIds().size()) {
            throw new NotFoundException("Fonte");
        }
        Set<UUID> toSet = replace ? ownedProfiles(userId, request.setProfileIds()) : Set.of();
        Set<UUID> toAdd = request.addProfileIds() == null ? Set.of() : ownedProfiles(userId, request.addProfileIds());
        Set<UUID> toRemove = request.removeProfileIds() == null ? Set.of() : new HashSet<>(request.removeProfileIds());
        Instant now = clock.instant();
        for (WatchedSource source : selected) {
            if (replace) {
                source.replaceProfiles(toSet, now);
            }
            if (!toAdd.isEmpty()) {
                source.addProfiles(toAdd, now);
            }
            if (!toRemove.isEmpty()) {
                source.removeProfiles(toRemove, now);
            }
            if (request.frequencyMinutes() != null) {
                source.changeFrequency(permitida(userId, request.frequencyMinutes()), now);
            }
            if (request.enabled() != null) {
                source.enable(request.enabled(), now);
            }
        }
        sources.flush();
        audit.record(userId, "source.bulk_updated", "source", null, selected.size() + " fonte(s)");
        return selected.stream().map(this::response).sorted((a, b) -> a.name().compareToIgnoreCase(b.name())).toList();
    }

    /**
     * Fonte assistida conferida pela pessoa: registra a conferência e agenda o próximo lembrete na frequência da fonte.
     * Fontes automáticas não são conferidas à mão: elas são coletadas ({@code POST /sources/{id}/run}).
     */
    @Transactional
    public RunResponse markChecked(UUID userId, UUID sourceId, CheckRequest request) {
        WatchedSource source = load(userId, sourceId);
        if (source.getCollectionMode() != CollectionMode.ASSISTED) {
            throw DomainException.conflict("automatic_source", "Esta fonte é coletada automaticamente. Use coletar agora.");
        }
        Instant now = clock.instant();
        int registered = request == null || request.jobsRegistered() == null ? 0 : request.jobsRegistered();
        String note = request == null || request.note() == null || request.note().isBlank() ? null : request.note().strip();
        String message = "Conferida" + (registered > 0 ? ": " + registered + " vaga(s) registrada(s)" : "") + (note == null ? "" : ". " + note);
        source.recordSuccess(WatchedSource.RunStatus.CHECKED, registered, message, now);
        SourceRun run = runs.save(new SourceRun(sourceId, SourceRun.Trigger.MANUAL, WatchedSource.RunStatus.CHECKED, registered,
                registered, 0, message, now, now));
        audit.record(userId, "source.checked", "source", sourceId, null);
        return RunResponse.of(run);
    }

    /** Fontes assistidas ativas cujo lembrete venceu: viram pendência "conferir". */
    @Transactional(readOnly = true)
    public List<SourceResponse> dueForCheck(UUID userId) {
        Instant now = clock.instant();
        return sources.findByUserIdOrderByNameAsc(userId).stream()
                .filter(s -> s.getCollectionMode() == CollectionMode.ASSISTED && s.isDue(now))
                .map(this::response)
                .toList();
    }

    /** Fontes automáticas ativas cuja última coleta falhou: viram pendência "integração com falha". */
    @Transactional(readOnly = true)
    public List<SourceResponse> failing(UUID userId) {
        return sources.findByUserIdOrderByNameAsc(userId).stream()
                .filter(s -> s.isEnabled() && s.getLastStatus() == WatchedSource.RunStatus.FAILED)
                .map(this::response)
                .toList();
    }

    @Transactional(readOnly = true)
    public long count(UUID userId) {
        return sources.countByUserId(userId);
    }

    /** Últimas 20 execuções (coletas ou conferências) da fonte, da mais recente para a mais antiga. */
    @Transactional(readOnly = true)
    public List<RunResponse> runs(UUID userId, UUID sourceId) {
        load(userId, sourceId);
        return runs.findBySourceIdOrderByStartedAtDesc(sourceId, PageRequest.of(0, 20)).stream().map(RunResponse::of).toList();
    }

    @Transactional
    public void delete(UUID userId, UUID sourceId) {
        WatchedSource source = load(userId, sourceId);
        sources.delete(source);
        audit.record(userId, "source.deleted", "source", sourceId, null);
    }

    WatchedSource load(UUID userId, UUID sourceId) {
        return sources.findByIdAndUserId(sourceId, userId).orElseThrow(() -> new NotFoundException("Fonte"));
    }

    SourceResponse response(WatchedSource s) {
        return new SourceResponse(s.getId(), s.getName(), s.getKind(), s.getKind().label(), s.getCollectionMode(),
                s.getIdentifier(), s.getUrl(), openUrl(s), s.getFrequencyMinutes(), s.isEnabled(), s.getProfileIds(),
                s.getKeywords(), s.getNextRunAt(), s.getLastRunAt(), s.getLastStatus(), s.getLastMessage(),
                s.getLastFound(), s.getConsecutiveFailures(), s.isDue(clock.instant()), s.isRunning(clock.instant()), s.getCreatedAt(),
                s.getVersion());
    }

    /** Página pública que a pessoa pode abrir para conferir a fonte. */
    static String openUrl(WatchedSource source) {
        String id = source.getIdentifier();
        return switch (source.getKind()) {
            case GREENHOUSE -> "https://boards.greenhouse.io/" + dev.jobdragon.sources.collect.AtsPaths.segment(id);
            case LEVER -> "https://jobs.lever.co/" + dev.jobdragon.sources.collect.AtsPaths.segment(id);
            case SMARTRECRUITERS -> "https://careers.smartrecruiters.com/" + dev.jobdragon.sources.collect.AtsPaths.segment(id);
            case ASHBY -> "https://jobs.ashbyhq.com/" + dev.jobdragon.sources.collect.AtsPaths.segment(id);
            default -> source.getUrl();
        };
    }

    private Set<UUID> ownedProfiles(UUID userId, Set<UUID> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        ids.forEach(id -> profiles.requireOwned(userId, id));
        return Set.copyOf(ids);
    }

    private static List<String> keywords(List<String> values) {
        return values == null ? List.of() : values.stream().map(String::strip).filter(v -> !v.isEmpty()).distinct().toList();
    }

    /** Valida o alvo da fonte e calcula a chave de deduplicação (tipo + board, ou tipo + URL canônica). */
    static Target target(SourceKind kind, String identifier, String url) {
        if (kind.mode() == CollectionMode.AUTOMATIC) {
            String id = identifier == null ? "" : identifier.strip();
            if (!SourceKind.validIdentifier(id)) {
                throw DomainException.badRequest("invalid_identifier",
                        "Informe o identificador do board no " + kind.label() + " (até 100 caracteres)");
            }
            return new Target(id, null, dedupKey(kind, id.toLowerCase(Locale.ROOT)));
        }
        if (url == null || url.isBlank()) {
            throw DomainException.badRequest("url_required", "Informe o endereço a vigiar no " + kind.label());
        }
        // O endereço fica como a pessoa colou: em busca, a query e o fragmento são os próprios filtros. A forma canônica
        // (que também valida http ou https) só serve para achar repetidas.
        String kept = url.strip();
        // Para achar repetidas: sem o currentJobId, que só diz qual vaga estava aberta na busca, e com o fragmento, que
        // em alguns sites guarda os filtros.
        int hash = kept.indexOf('#');
        String fragment = hash < 0 ? "" : kept.substring(hash);
        String canonical = UrlCanonicalizer.canonicalize(kept.replaceAll("([?&])currentJobId=[^&#]*&?", "$1"));
        return new Target(null, kept, dedupKey(kind, canonical + fragment));
    }

    private static String dedupKey(SourceKind kind, String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest((kind.name() + "|" + value).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível", ex);
        }
    }

    record Target(String identifier, String url, String dedupKey) {
    }
}
