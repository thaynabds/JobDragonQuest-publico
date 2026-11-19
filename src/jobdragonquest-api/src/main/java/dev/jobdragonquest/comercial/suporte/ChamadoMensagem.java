package dev.jobdragonquest.comercial.suporte;

import java.time.Instant;
import java.util.UUID;

import dev.jobdragonquest.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Mensagem de um chamado. O texto é guardado e devolvido como texto puro: o painel nunca o interpreta como HTML. */
@Entity
@Table(name = "chamado_mensagem")
public class ChamadoMensagem extends AssignedIdEntity {

    @Id
    private UUID id;

    @Column(name = "chamado_id", nullable = false)
    private UUID chamadoId;

    @Column(name = "autor_id")
    private UUID autorId;

    @Column(name = "da_equipe", nullable = false)
    private boolean daEquipe;

    @Column(nullable = false, length = 5000)
    private String texto;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    protected ChamadoMensagem() {
    }

    ChamadoMensagem(UUID chamadoId, UUID autorId, boolean daEquipe, String texto, Instant agora) {
        this.id = UUID.randomUUID();
        this.chamadoId = chamadoId;
        this.autorId = autorId;
        this.daEquipe = daEquipe;
        this.texto = texto;
        this.criadaEm = agora;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public boolean isDaEquipe() {
        return daEquipe;
    }

    public String getTexto() {
        return texto;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }
}
