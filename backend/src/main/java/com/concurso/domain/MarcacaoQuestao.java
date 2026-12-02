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

/** Marcacao pessoal do aluno numa questao ("tive duvida"), usada no modo de revisao. */
@Entity
@Table(name = "marcacoes_questao",
        uniqueConstraints = @UniqueConstraint(name = "uk_marcacoes_questao", columnNames = {"usuario_id", "question_id"}),
        indexes = @Index(name = "idx_marcacoes_usuario", columnList = "usuario_id"))
public class MarcacaoQuestao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(nullable = false)
    private boolean duvida;

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm = Instant.now();

    public MarcacaoQuestao() {
    }

    public MarcacaoQuestao(Long usuarioId, Long questionId) {
        this.usuarioId = usuarioId;
        this.questionId = questionId;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getQuestionId() { return questionId; }
    public boolean isDuvida() { return duvida; }
    public void setDuvida(boolean duvida) { this.duvida = duvida; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public void setAtualizadaEm(Instant atualizadaEm) { this.atualizadaEm = atualizadaEm; }
}
