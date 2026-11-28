package dev.jobdragonquest.privacy;

import java.io.BufferedOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * Exige a senha (quem roubou só a sessão não leva tudo) e vale uma vez por dia. O ZIP é montado num arquivo temporário
 * (só o dono do processo lê) e enviado aos pedaços: a memória usada não cresce com a cota da conta (até 200 MB).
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

    /** ZIP pronto no disco. Ler {@link #open()} até o fim e fechar apaga o arquivo. */
    public record Export(Path path, long size) {

        public InputStream open() throws IOException {
            return new FilterInputStream(Files.newInputStream(path)) {
                @Override
                public void close() throws IOException {
                    try {
                        super.close();
                    } finally {
                        Files.deleteIfExists(path);
                    }
                }
            };
        }
    }

    @Transactional
    public Export export(UUID userId, String password) {
        auth.confirmPassword(userId, password);
        Instant now = clock.instant();
        Long recentes = jdbc.queryForObject("select count(*) from audit_log where user_id = ? and action = 'privacy.exported' and created_at > ?",
                Long.class, userId, Timestamp.from(now.minus(INTERVALO)));
        if (recentes != null && recentes > 0) {
            throw new DomainException(HttpStatus.TOO_MANY_REQUESTS, "export_limit", "Você já baixou seus dados nas últimas 24 horas. Tente amanhã.");
        }
        Path path = null;
        try {
            path = Files.createTempFile("jdq-export-", ".zip");
            path.toFile().deleteOnExit();
            int files;
            try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(path)), StandardCharsets.UTF_8)) {
                files = write(zip, userId, now);
            }
            audit.record(userId, "privacy.exported", "user", userId, files + " arquivo(s)");
            return new Export(path, Files.size(path));
        } catch (IOException | RuntimeException ex) {
            if (path != null) {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // deleteOnExit continua valendo
                }
            }
            if (ex instanceof IOException io) {
                throw new UncheckedIOException(io);
            }
            throw (RuntimeException) ex;
        }
    }

    private int write(ZipOutputStream zip, UUID userId, Instant now) throws IOException {
        put(zip, "LEIA-ME.txt", ("Seus dados no JobDragonQuest, gerados em " + now + ".\n\n"
                + "dados/: uma pasta com um arquivo JSON por tipo de informação (conta, perfis, vagas, candidaturas, avisos...).\n"
                + "arquivos/: os documentos que você enviou, do jeito que enviou.\n\n"
                + "Por segurança, ficam de fora o hash da sua senha, as sessões abertas, os códigos de recuperação e os tokens.\n"
                + "Guarde este arquivo em lugar seguro: ele tem informações pessoais.\n").getBytes(StandardCharsets.UTF_8));
        ExportWriter out = new ExportWriter(jdbc, zip);
        contributors.forEach(c -> c.contribute(userId, out));
        for (var section : out.sections().entrySet()) {
            put(zip, "dados/" + section.getKey() + ".json", json.writerWithDefaultPrettyPrinter().writeValueAsBytes(section.getValue()));
        }
        return out.fileCount();
    }

    private static void put(ZipOutputStream zip, String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
    }
}
