package dev.jobdragonquest.privacy;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Junta as seções do ZIP. Toda linha passa por uma limpeza: colunas de segredo (hash de senha, de token ou de código de
 * recuperação) e binários nunca entram no JSON; valores de configuração com nome de chave ou token são mascarados.
 */
public final class ExportWriter {

    private static final Set<String> NUNCA = Set.of("password_hash", "token_hash", "code_hash", "data");

    private final JdbcTemplate jdbc;
    private final Map<String, List<Map<String, Object>>> sections = new LinkedHashMap<>();
    private final Map<String, byte[]> files = new LinkedHashMap<>();

    ExportWriter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Roda a consulta (sempre com parâmetros) e guarda as linhas limpas na seção. */
    public void table(String section, String sql, Object... params) {
        List<Map<String, Object>> rows = jdbc.queryForList(sql, params).stream().map(ExportWriter::clean).toList();
        sections.computeIfAbsent(section, k -> new java.util.ArrayList<>()).addAll(rows);
    }

    /** Arquivo original, num nome sem pasta e sem caractere estranho (o ZIP nunca escreve fora da pasta de quem abre). */
    public void file(String name, byte[] data) {
        String safe = name.replaceAll("[^\\p{L}\\p{N}._ -]", "_").replaceAll("^\\.+", "_");
        files.put("arquivos/" + (safe.isBlank() ? "arquivo" : safe), data);
    }

    Map<String, List<Map<String, Object>>> sections() {
        return sections;
    }

    Map<String, byte[]> files() {
        return files;
    }

    private static Map<String, Object> clean(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        boolean secretSetting = row.containsKey("setting_key")
                && String.valueOf(row.get("setting_key")).toLowerCase(Locale.ROOT).matches(".*(key|token|secret|senha|password).*");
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
