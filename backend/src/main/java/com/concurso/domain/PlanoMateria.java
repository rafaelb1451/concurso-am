package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Dificuldade que o aluno declarou em uma materia do plano (1 facil, 2 media, 3 dificil). */
@Entity
@Table(name = "plano_materias",
        uniqueConstraints = @UniqueConstraint(name = "uk_plano_materias", columnNames = {"plano_id", "materia"}))
public class PlanoMateria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plano_id", nullable = false)
    private Long planoId;

    @Column(nullable = false, length = 60)
    private String materia;

    @Column(nullable = false)
    private int dificuldade = 2;

    public PlanoMateria() {
    }

    public PlanoMateria(Long planoId, String materia, int dificuldade) {
        this.planoId = planoId;
        this.materia = materia;
        this.dificuldade = dificuldade;
    }

    public Long getId() { return id; }
    public Long getPlanoId() { return planoId; }
    public String getMateria() { return materia; }
    public int getDificuldade() { return dificuldade; }
    public void setDificuldade(int dificuldade) { this.dificuldade = dificuldade; }
}
