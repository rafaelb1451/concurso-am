package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Critério do espelho de correção de um tema, com o peso (pontos máximos) que vale. */
@Entity
@Table(name = "discursiva_criterios",
        uniqueConstraints = @UniqueConstraint(name = "uk_discursiva_criterios_tema_ordem",
                columnNames = {"tema_id", "ordem"}))
public class DiscursivaCriterio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tema_id", nullable = false)
    private Long temaId;

    @Column(nullable = false)
    private int ordem;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Column(name = "pontos_max", nullable = false)
    private int pontosMax;

    public Long getId() { return id; }
    public Long getTemaId() { return temaId; }
    public void setTemaId(Long temaId) { this.temaId = temaId; }
    public int getOrdem() { return ordem; }
    public void setOrdem(int ordem) { this.ordem = ordem; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public int getPontosMax() { return pontosMax; }
    public void setPontosMax(int pontosMax) { this.pontosMax = pontosMax; }
}
