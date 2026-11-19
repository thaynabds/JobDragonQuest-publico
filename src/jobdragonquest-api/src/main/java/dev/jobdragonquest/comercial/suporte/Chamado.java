package dev.jobdragonquest.comercial.suporte;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import dev.jobdragonquest.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chamado")
public class Chamado extends AssignedIdEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Assunto assunto;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Situacao situacao;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected Chamado() {
    }

    Chamado(UUID userId, Assunto assunto, String titulo, Instant agora) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.assunto = assunto;
        this.titulo = titulo;
        this.situacao = Situacao.ABERTO;
        this.criadoEm = agora;
        this.atualizadoEm = agora;
    }

    void mudar(Situacao nova, Instant agora) {
        this.situacao = nova;
        this.atualizadoEm = agora;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public Assunto getAssunto() {
        return assunto;
    }

    public String getTitulo() {
        return titulo;
    }

    public Situacao getSituacao() {
        return situacao;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
