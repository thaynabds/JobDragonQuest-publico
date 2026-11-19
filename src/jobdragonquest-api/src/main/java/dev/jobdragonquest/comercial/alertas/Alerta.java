package dev.jobdragonquest.comercial.alertas;

import java.time.Instant;
import java.util.UUID;

import dev.jobdragonquest.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Alerta de atividade suspeita para a equipe. A chave única impede repetir o mesmo alerta. */
@Entity
@Table(name = "alerta")
public class Alerta extends AssignedIdEntity {

    @Id
    private UUID id;

    @Column(nullable = false, length = 160)
    private String chave;

    @Column(nullable = false, length = 40)
    private String tipo;

    @Column(nullable = false, length = 20)
    private String nivel;

    @Column(name = "user_id")
    private UUID userId;

    @Column(nullable = false, length = 300)
    private String detalhe;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "resolvido_em")
    private Instant resolvidoEm;

    @Column(name = "resolvido_por")
    private UUID resolvidoPor;

    protected Alerta() {
    }

    Alerta(String chave, String tipo, String nivel, UUID userId, String detalhe, Instant agora) {
        this.id = UUID.randomUUID();
        this.chave = chave;
        this.tipo = tipo;
        this.nivel = nivel;
        this.userId = userId;
        this.detalhe = detalhe;
        this.criadoEm = agora;
    }

    void resolver(UUID por, Instant agora) {
        this.resolvidoEm = agora;
        this.resolvidoPor = por;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getTipo() {
        return tipo;
    }

    public String getNivel() {
        return nivel;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getDetalhe() {
        return detalhe;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getResolvidoEm() {
        return resolvidoEm;
    }
}
