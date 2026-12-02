package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;

/** Andamento do aluno em um topico do edital. Sem linha = topico ainda nao iniciado. */
@Entity
@Table(name = "progresso_topico",
        uniqueConstraints = @UniqueConstraint(name = "uk_progresso_topico",
                columnNames = {"usuario_id", "edital_id", "chave"}),
        indexes = @Index(name = "idx_progresso_usuario", columnList = "usuario_id, edital_id"))
public class ProgressoTopico {

    public enum Status { NAO_INICIADO, ESTUDANDO, ESTUDADO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "edital_id", nullable = false)
    private Long editalId;

    @Column(nullable = false, length = 200)
    private String chave;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    /** Dia em que o topico foi marcado como estudado (base das revisoes). */
    @Column(name = "estudado_em")
    private LocalDate estudadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getEditalId() { return editalId; }
    public void setEditalId(Long editalId) { this.editalId = editalId; }
    public String getChave() { return chave; }
    public void setChave(String chave) { this.chave = chave; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDate getEstudadoEm() { return estudadoEm; }
    public void setEstudadoEm(LocalDate estudadoEm) { this.estudadoEm = estudadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
