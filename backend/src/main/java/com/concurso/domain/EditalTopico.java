package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * No da arvore do edital verticalizado. A {@code chave} e' estavel entre reimportacoes (deriva de
 * materia + assunto); o progresso do aluno e as revisoes referenciam a chave, nunca o id, para que
 * a reconstrucao dos topicos nao apague o historico. Topico que sai do edital vira {@code ativo=false}.
 */
@Entity
@Table(name = "edital_topicos", uniqueConstraints =
        @UniqueConstraint(name = "uk_edital_topicos_chave", columnNames = {"edital_id", "chave"}))
public class EditalTopico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "edital_id", nullable = false)
    private Long editalId;

    @Column(nullable = false, length = 200)
    private String chave;

    /** Topico pai (subtopico); nulo para topicos de primeiro nivel dentro da materia. */
    @Column(name = "pai_chave", length = 200)
    private String paiChave;

    @Column(nullable = false, length = 60)
    private String materia;

    /** Nome exibido; para topico vindo do banco e' o proprio assunto das questoes. */
    @Column(nullable = false, length = 200)
    private String nome;

    /** Assunto das questoes do banco (filtro "praticar"); nulo no topico "demais assuntos". */
    @Column(length = 120)
    private String assunto;

    @Column(nullable = false)
    private int ordem;

    /** Peso relativo da materia na prova (1 a 3), usado pelo motor de cronograma. */
    @Column(nullable = false)
    private int peso = 1;

    /** Questoes ativas do banco neste topico para o certame. */
    @Column(nullable = false)
    private int questoes;

    @Column(nullable = false)
    private boolean ativo = true;

    public Long getId() { return id; }
    public Long getEditalId() { return editalId; }
    public void setEditalId(Long editalId) { this.editalId = editalId; }
    public String getChave() { return chave; }
    public void setChave(String chave) { this.chave = chave; }
    public String getPaiChave() { return paiChave; }
    public void setPaiChave(String paiChave) { this.paiChave = paiChave; }
    public String getMateria() { return materia; }
    public void setMateria(String materia) { this.materia = materia; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getAssunto() { return assunto; }
    public void setAssunto(String assunto) { this.assunto = assunto; }
    public int getOrdem() { return ordem; }
    public void setOrdem(int ordem) { this.ordem = ordem; }
    public int getPeso() { return peso; }
    public void setPeso(int peso) { this.peso = peso; }
    public int getQuestoes() { return questoes; }
    public void setQuestoes(int questoes) { this.questoes = questoes; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
}
