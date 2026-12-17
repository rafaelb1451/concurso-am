package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/** Curtida de um aluno em um comentario (uma por aluno). */
@Entity
@Table(name = "curtidas_comentario", uniqueConstraints =
        @UniqueConstraint(name = "uk_curtida_comentario", columnNames = {"comentario_id", "usuario_id"}))
public class CurtidaComentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "comentario_id", nullable = false)
    private Long comentarioId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm = Instant.now();

    public Long getId() { return id; }
    public Long getComentarioId() { return comentarioId; }
    public void setComentarioId(Long comentarioId) { this.comentarioId = comentarioId; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Instant getCriadaEm() { return criadaEm; }
}
