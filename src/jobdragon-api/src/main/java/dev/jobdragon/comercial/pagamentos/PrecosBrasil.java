package dev.jobdragon.comercial.pagamentos;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import dev.jobdragon.comercial.planos.Plano;

/**
 * Preço por mês em reais de cada plano em cada período (#275), igual à página de vendas
 * (src/jobdragon-web/src/comercial/apresentacao/planos.ts). O total cobrado é o preço por mês × os meses.
 * Um teste confere os dois arquivos: mudar um sem o outro quebra o build.
 */
public final class PrecosBrasil {

    public static final List<Integer> PERIODOS = List.of(1, 3, 6, 12);

    static final Map<Plano, Map<Integer, BigDecimal>> POR_MES = Map.of(
            Plano.ESSENCIAL, Map.of(1, new BigDecimal("69.90"), 3, new BigDecimal("64.90"), 6, new BigDecimal("62.90"), 12, new BigDecimal("59.90")),
            Plano.PRO, Map.of(1, new BigDecimal("119.90"), 3, new BigDecimal("107.90"), 6, new BigDecimal("101.90"), 12, new BigDecimal("95.90")),
            Plano.ELITE, Map.of(1, new BigDecimal("199.90"), 3, new BigDecimal("179.90"), 6, new BigDecimal("169.90"), 12, new BigDecimal("159.90")));

    private PrecosBrasil() {
    }

    public static BigDecimal porMes(Plano plano, int meses) {
        BigDecimal valor = POR_MES.get(plano).get(meses);
        if (valor == null) {
            throw dev.jobdragon.common.error.DomainException.badRequest("invalid_period", "Escolha 1, 3, 6 ou 12 meses");
        }
        return valor;
    }

    public static BigDecimal total(Plano plano, int meses) {
        return porMes(plano, meses).multiply(BigDecimal.valueOf(meses)).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
