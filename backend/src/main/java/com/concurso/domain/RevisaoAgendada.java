package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.time.LocalDate;

/** Revisao espacada de um topico estudado (etapa = dias apos o estudo: 1, 7, 30). */
@Entity
@Table(name = "revisoes_agendadas",
        uniqueConstraints = @UniqueConstraint(name = "uk_revisoes_agendadas",
                columnNames = {"usuario_id", "edital_id", "chave", "etapa"}),
        indexes = @Index(name = "idx_revisoes_pendentes", columnList = "usuario_id, devida_em"))
public class RevisaoAgendada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "edital_id", nullable = false)
    private Long editalId;

    @Column(nullable = false, length = 200)
    private String chave;

    @Column(nullable = false)
    private int etapa;

    @Column(name = "devida_em", nullable = false)
    private LocalDate devidaEm;

    @Column(name = "feita_em")
    private Instant feitaEm;

    public RevisaoAgendada() {
    }

    public RevisaoAgendada(Long usuarioId, Long editalId, String chave, int etapa, LocalDate devidaEm) {
        this.usuarioId = usuarioId;
        this.editalId = editalId;
        this.chave = chave;
        this.etapa = etapa;
        this.devidaEm = devidaEm;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getEditalId() { return editalId; }
    public String getChave() { return chave; }
    public int getEtapa() { return etapa; }
    public LocalDate getDevidaEm() { return devidaEm; }
    public void setDevidaEm(LocalDate devidaEm) { this.devidaEm = devidaEm; }
    public Instant getFeitaEm() { return feitaEm; }
    public void setFeitaEm(Instant feitaEm) { this.feitaEm = feitaEm; }
}
