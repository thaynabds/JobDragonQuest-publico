package dev.jobdragon.comercial.planos;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import dev.jobdragon.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Plano de uma conta (no máximo um por conta). */
@Entity
@Table(name = "assinatura")
public class Assinatura extends AssignedIdEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Plano plano;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Origem origem;

    @Column(nullable = false)
    private Instant inicio;

    private Instant fim;

    @Column(length = 300)
    private String motivo;

    @Column(name = "concedida_por")
    private UUID concedidaPor;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Provedor provedor;

    /** Id da assinatura recorrente na provedora (para renovar e cancelar). Vazio em pagamento avulso. */
    @Column(name = "assinatura_externa", length = 120)
    private String assinaturaExterna;

    /** Quando a pessoa cancelou a renovação. O plano segue até {@code fim}; uma assinatura nova limpa este campo. */
    @Column(name = "renovacao_cancelada_em")
    private Instant renovacaoCanceladaEm;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm;

    protected Assinatura() {
    }

    Assinatura(UUID userId, Instant agora) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.criadaEm = agora;
    }

    void cortesia(Plano plano, String motivo, Instant fim, UUID concedidaPor, Instant agora) {
        this.plano = plano;
        this.origem = Origem.CORTESIA;
        this.inicio = agora;
        this.fim = fim;
        this.motivo = motivo;
        this.concedidaPor = concedidaPor;
        this.provedor = null;
        this.assinaturaExterna = null;
        this.atualizadaEm = agora;
    }

    /** Teste grátis: o plano completo por alguns dias, uma vez por conta. */
    void teste(Plano plano, Instant fim, Instant agora) {
        this.plano = plano;
        this.origem = Origem.TESTE;
        this.inicio = agora;
        this.fim = fim;
        this.provedor = null;
        this.assinaturaExterna = null;
        this.atualizadaEm = agora;
    }

    /** Plano pago valendo até {@code fim}. Troca de plano ou de provedora começa um período novo. */
    void paga(Plano plano, Provedor provedor, String assinaturaExterna, Instant fim, Instant agora) {
        if (this.origem != Origem.PAGA || this.plano != plano || this.provedor != provedor) {
            this.inicio = agora;
        }
        this.plano = plano;
        this.origem = Origem.PAGA;
        this.provedor = provedor;
        if (assinaturaExterna != null) {
            if (!assinaturaExterna.equals(this.assinaturaExterna)) {
                this.renovacaoCanceladaEm = null;
            }
            this.assinaturaExterna = assinaturaExterna;
        }
        this.fim = fim;
        this.motivo = null;
        this.concedidaPor = null;
        this.atualizadaEm = agora;
    }

    void cancelarRenovacao(Instant agora) {
        this.renovacaoCanceladaEm = agora;
        this.atualizadaEm = agora;
    }

    /** Vai cobrar sozinha no fim do período: paga, com assinatura na provedora e sem cancelamento pedido. */
    public boolean renovaSozinha() {
        return origem == Origem.PAGA && assinaturaExterna != null && renovacaoCanceladaEm == null;
    }

    public Instant getRenovacaoCanceladaEm() {
        return renovacaoCanceladaEm;
    }

    /** Valendo agora: sem fim, ou com fim no futuro. */
    public boolean ativa(Instant agora) {
        return fim == null || fim.isAfter(agora);
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public Plano getPlano() {
        return plano;
    }

    public Origem getOrigem() {
        return origem;
    }

    public Instant getFim() {
        return fim;
    }

    public Provedor getProvedor() {
        return provedor;
    }

    public String getAssinaturaExterna() {
        return assinaturaExterna;
    }

    public String getMotivo() {
        return motivo;
    }
}
