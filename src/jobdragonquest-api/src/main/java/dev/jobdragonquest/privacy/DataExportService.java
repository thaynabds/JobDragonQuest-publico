package dev.jobdragonquest.privacy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.jobdragonquest.audit.AuditService;
import dev.jobdragonquest.common.error.DomainException;
import dev.jobdragonquest.identity.AuthService;
import tools.jackson.databind.json.JsonMapper;

/**
 * "Baixar todos os meus dados" (#265, LGPD art. 18): um ZIP com cada tabela da pessoa em JSON e os arquivos originais.
 * Exige a senha (quem roubou só a sessão não leva tudo) e vale uma vez por dia.
 */
@Service
public class DataExportService {

    private static final Duration INTERVALO = Duration.ofDays(1);

    private final List<ExportContributor> contributors;
    private final JdbcTemplate jdbc;
    private final AuthService auth;
    private final AuditService audit;
    private final Clock clock;
    private final JsonMapper json = JsonMapper.builder().build();

    public DataExportService(List<ExportContributor> contributors, JdbcTemplate jdbc, AuthService auth, AuditService audit, Clock clock) {
        this.contributors = contributors;
        this.jdbc = jdbc;
        this.auth = auth;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public byte[] export(UUID userId, String password) {
        auth.confirmPassword(userId, password);
        Instant now = clock.instant();
        Long recentes = jdbc.queryForObject("select count(*) from audit_log where user_id = ? and action = 'privacy.exported' and created_at > ?",
                Long.class, userId, Timestamp.from(now.minus(INTERVALO)));
        if (recentes != null && recentes > 0) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "export_limit", "Você já baixou seus dados nas últimas 24 horas. Tente amanhã.");
        }
        ExportWriter out = new ExportWriter(jdbc);
        contributors.forEach(c -> c.contribute(userId, out));
        byte[] zip = zip(out, now);
        audit.record(userId, "privacy.exported", "user", userId, out.files().size() + " arquivo(s)");
        return zip;
    }

    private byte[] zip(ExportWriter out, Instant now) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            put(zip, "LEIA-ME.txt", ("Seus dados no JobDragonQuest, gerados em " + now + ".\n\n"
                    + "dados/: uma pasta com um arquivo JSON por tipo de informação (conta, perfis, vagas, candidaturas, avisos...).\n"
                    + "arquivos/: os documentos que você enviou, do jeito que enviou.\n\n"
                    + "Por segurança, ficam de fora o hash da sua senha, as sessões abertas, os códigos de recuperação e os tokens.\n"
                    + "Guarde este arquivo em lugar seguro: ele tem informações pessoais.\n").getBytes(StandardCharsets.UTF_8));
            for (var section : out.sections().entrySet()) {
                put(zip, "dados/" + section.getKey() + ".json", json.writerWithDefaultPrettyPrinter().writeValueAsBytes(section.getValue()));
            }
            for (var file : out.files().entrySet()) {
                put(zip, file.getKey(), file.getValue());
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    private static void put(ZipOutputStream zip, String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }
}
