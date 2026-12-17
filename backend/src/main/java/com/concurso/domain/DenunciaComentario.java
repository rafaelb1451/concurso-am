package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Denuncia de um comentario por outro aluno; o admin remove o comentario ou descarta a denuncia. */
@Entity
@Table(name = "denuncias_comentario")
public class DenunciaComentario {

    public enum Status { ABERTA, RESOLVIDA, DESCARTADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "comentario_id", nullable = false)
    private Long comentarioId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(length = 300)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.ABERTA;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm = Instant.now();

    @Column(name = "resolvida_em")
    private Instant resolvidaEm;

    public Long getId() { return id; }
    public Long getComentarioId() { return comentarioId; }
    public void setComentarioId(Long comentarioId) { this.comentarioId = comentarioId; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getResolvidaEm() { return resolvidaEm; }
    public void setResolvidaEm(Instant resolvidaEm) { this.resolvidaEm = resolvidaEm; }
}
