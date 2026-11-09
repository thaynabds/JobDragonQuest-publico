package dev.jobdragonquest.documents;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Issue #172: Word gerado por outros programas usa outro prefixo no XML e tem de manter as linhas. */
class DocumentTextDocxTest {

    private static byte[] docx(String p) throws Exception {
        String xml = "<%1$s:document><%1$s:p><%1$s:r><%1$s:t>Linha um</%1$s:t></%1$s:r></%1$s:p><%1$s:p><%1$s:r><%1$s:t>Linha</%1$s:t><%1$s:br %1$s:type=\"page\"/><%1$s:t>dois</%1$s:t></%1$s:r></%1$s:p></%1$s:document>".formatted(p);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write(xml.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    @ParameterizedTest
    @ValueSource(strings = {"w", "ns0"})
    void keepsLinesWhateverThePrefix(String prefix) throws Exception {
        assertThat(DocumentText.extract(DocumentText.Type.DOCX, docx(prefix))).isEqualTo("Linha um\nLinha\ndois");
    }
}
