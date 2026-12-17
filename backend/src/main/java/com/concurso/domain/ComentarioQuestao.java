package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/** Comentario de um aluno em uma questao, visivel aos demais alunos. */
@Entity
@Table(name = "comentarios_questao", indexes = {
        @Index(name = "idx_comentarios_question", columnList = "question_id, criado_em"),
        @Index(name = "idx_comentarios_usuario", columnList = "usuario_id")
})
public class ComentarioQuestao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "question_id", nullable = false)
    private Long questionId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    /** Null no comentario principal; id do comentario respondido (so' um nivel de resposta). */
    @Column(name = "parent_id")
    private Long parentId;

    @Column(nullable = false, length = 1000)
    private String texto;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    public Long getId() { return id; }
    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public Instant getCriadoEm() { return criadoEm; }
}
