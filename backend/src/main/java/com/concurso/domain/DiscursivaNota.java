package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Nota de autoavaliação do aluno em um critério de uma resposta. */
@Entity
@Table(name = "discursiva_notas",
        uniqueConstraints = @UniqueConstraint(name = "uk_discursiva_notas_resposta_criterio",
                columnNames = {"resposta_id", "criterio_id"}))
public class DiscursivaNota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resposta_id", nullable = false)
    private Long respostaId;

    @Column(name = "criterio_id", nullable = false)
    private Long criterioId;

    @Column(nullable = false)
    private int nota;

    public DiscursivaNota() {
    }

    public DiscursivaNota(Long respostaId, Long criterioId, int nota) {
        this.respostaId = respostaId;
        this.criterioId = criterioId;
        this.nota = nota;
    }

    public Long getId() { return id; }
    public Long getRespostaId() { return respostaId; }
    public Long getCriterioId() { return criterioId; }
    public int getNota() { return nota; }
    public void setNota(int nota) { this.nota = nota; }
}
