package dev.jobdragon.comercial.planos;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import dev.jobdragon.comercial.pagamentos.PrecosBrasil;

/** O checkout cobra o mesmo que a página de vendas mostra (#275), nos 4 períodos de cada plano. */
class PrecosAlinhadosTest {

    @Test
    void precosDoCheckoutIguaisAosDaPagina() throws Exception {
        String ts = Files.readString(Path.of("../jobdragon-web/src/comercial/apresentacao/planos.ts"));
        Map<String, Plano> planos = Map.of("essencial", Plano.ESSENCIAL, "pro", Plano.PRO, "elite", Plano.ELITE);
        Map<String, Integer> periodos = Map.of("mensal", 1, "trimestral", 3, "semestral", 6, "anual", 12);
        int conferidos = 0;
        for (var plano : planos.entrySet()) {
            Matcher linha = Pattern.compile(plano.getKey() + ": \\{([^}]*)\\}").matcher(ts);
            assertThat(linha.find()).as("plano " + plano.getKey() + " na página").isTrue();
            for (var periodo : periodos.entrySet()) {
                Matcher valor = Pattern.compile(periodo.getKey() + ": (\\d+)").matcher(linha.group(1));
                assertThat(valor.find()).isTrue();
                BigDecimal pagina = new BigDecimal(valor.group(1)).movePointLeft(2);
                assertThat(PrecosBrasil.porMes(plano.getValue(), periodo.getValue())).as(plano.getKey() + " " + periodo.getKey()).isEqualByComparingTo(pagina);
                conferidos++;
            }
        }
        assertThat(conferidos).isEqualTo(12);
        assertThat(PrecosBrasil.total(Plano.PRO, 12)).isEqualByComparingTo("1150.80");
    }
}
