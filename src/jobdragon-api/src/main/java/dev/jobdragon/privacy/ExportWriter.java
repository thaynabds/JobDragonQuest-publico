package dev.jobdragon.privacy;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Junta as seções do ZIP. Toda linha passa por uma limpeza: colunas de segredo (hash de senha, de token ou de código de
 * recuperação) e binários nunca entram no JSON; valores de configuração com nome de chave ou token são mascarados.
 * Os arquivos vão direto para o ZIP (em disco), um de cada vez: nunca ficam todos juntos na memória.
 */
public final class ExportWriter {

    private static final Set<String> NUNCA = Set.of("password_hash", "token_hash", "code_hash", "data");

    private final JdbcTemplate jdbc;
    private final ZipOutputStream zip;
    private final Map<String, List<Map<String, Object>>> sections = new LinkedHashMap<>();
    private final Set<String> names = new HashSet<>();
    private int files;

    ExportWriter(JdbcTemplate jdbc, ZipOutputStream zip) {
        this.jdbc = jdbc;
        this.zip = zip;
    }

    /** Roda a consulta (sempre com parâmetros) e guarda as linhas limpas na seção. */
    public void table(String section, String sql, Object... params) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, params).stream().map(ExportWriter::clean).toList();
        sections.computeIfAbsent(section, k -> new java.util.ArrayList<>()).addAll(rows);
    }

    /** Linhas já prontas (por exemplo, dados que ficam cifrados no banco e o módulo decifra para a própria pessoa). */
    public void rows(String section, List<Map<String, Object>> rows) {
        sections.computeIfAbsent(section, k -> new java.util.ArrayList<>()).addAll(rows);
    }

    /** Arquivo original, num nome sem pasta e sem caractere estranho (o ZIP nunca escreve fora da pasta de quem abre). */
    public void file(String name, byte[] data) {
        file(name, new java.io.ByteArrayInputStream(data));
    }

    /** Igual ao de bytes, mas copia o conteúdo aos pedaços para o ZIP, sem guardar o arquivo inteiro. */
    public void file(String name, InputStream data) {
        String safe = name.replaceAll("[^\\p{L}\\p{N}._ -]", "_").replaceAll("^\\.+", "_");
        String entry = unique("arquivos/" + (safe.isBlank() ? "arquivo" : safe));
        try (InputStream in = data) {
            zip.putNextEntry(new ZipEntry(entry));
            in.transferTo(zip);
            zip.closeEntry();
            files++;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private String unique(String entry) {
        String candidate = entry;
        for (int i = 2; !names.add(candidate); i++) {
            candidate = entry + "-" + i;
        }
        return candidate;
    }

    Map<String, List<Map<String, Object>>> sections() {
        return sections;
    }

    int fileCount() {
        return files;
    }

    private static Map<String, Object> clean(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        boolean secretSetting = row.containsKey("setting_key")
                && String.valueOf(row.get("setting_key")).toLowerCase(Locale.ROOT).matches(".*(key|token|secret|senha|password|documentos).*");
        row.forEach((column, value) -> {
            String name = column.toLowerCase(Locale.ROOT);
            if (NUNCA.contains(name) || value instanceof byte[]) {
                return;
            }
            if (secretSetting && name.equals("setting_value")) {
                out.put(name, "(oculto por segurança)");
                return;
            }
            out.put(name, value(value));
        });
        return out;
    }

    private static Object value(Object value) {
        if (value instanceof Timestamp ts) {
            return ts.toInstant().toString();
        }
        if (value instanceof OffsetDateTime odt) {
            return odt.toInstant().toString();
        }
        if (value instanceof java.util.UUID || value instanceof java.sql.Date || value instanceof java.time.temporal.Temporal) {
            return value.toString();
        }
        if (value instanceof java.sql.Clob || value instanceof java.sql.Array) {
            return String.valueOf(value);
        }
        return value;
    }
}
