package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * Tema do treino de discursiva: uma redação ou uma situação-problema de um certame.
 *
 * <p>Conteúdo autoral que entra pelo seed {@code seed-discursiva.json}, identificado por
 * {@code codigo}. {@code respostaModelo}, {@code errosComuns}, {@code fundamento} e os critérios
 * formam o espelho: só saem da API depois que o aluno envia a própria resposta, e nunca em
 * página pública.</p>
 */
@Entity
@Table(name = "discursiva_temas",
        uniqueConstraints = @UniqueConstraint(name = "uk_discursiva_temas_codigo", columnNames = "codigo"))
public class DiscursivaTema {

    public static final String REDACAO = "REDACAO";
    public static final String SITUACAO_PROBLEMA = "SITUACAO_PROBLEMA";
    public static final String QUESTAO = "QUESTAO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String codigo;

    @Column(nullable = false, length = 20)
    private String certame;

    /** {@link #REDACAO}, {@link #SITUACAO_PROBLEMA} ou {@link #QUESTAO}. */
    @Column(nullable = false, length = 20)
    private String tipo;

    /** Formação exigida da situação-problema (DIREITO, TI, DADOS_REGULACAO, QUALQUER); nulo na redação. */
    @Column(length = 30)
    private String formacao;

    @Column(nullable = false, length = 120)
    private String materia;

    @Column(nullable = false, length = 160)
    private String assunto;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String enunciado;

    @Column(name = "limite_linhas", nullable = false)
    private int limiteLinhas;

    /** Mínimo de linhas exigido pelo formato; nulo quando o edital não traz mínimo. */
    @Column(name = "linhas_minimas")
    private Integer linhasMinimas;

    @Column(name = "pontuacao_maxima", nullable = false)
    private int pontuacaoMaxima;

    @Column(name = "resposta_modelo", nullable = false, columnDefinition = "TEXT")
    private String respostaModelo;

    /** Um erro comum por linha. */
    @Column(name = "erros_comuns", columnDefinition = "TEXT")
    private String errosComuns;

    @Column(columnDefinition = "TEXT")
    private String fundamento;

    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean ativo = true;

    @Column(nullable = false)
    private int ordem;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getCertame() { return certame; }
    public void setCertame(String certame) { this.certame = certame; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getFormacao() { return formacao; }
    public void setFormacao(String formacao) { this.formacao = formacao; }
    public String getMateria() { return materia; }
    public void setMateria(String materia) { this.materia = materia; }
    public String getAssunto() { return assunto; }
    public void setAssunto(String assunto) { this.assunto = assunto; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getEnunciado() { return enunciado; }
    public void setEnunciado(String enunciado) { this.enunciado = enunciado; }
    public int getLimiteLinhas() { return limiteLinhas; }
    public void setLimiteLinhas(int limiteLinhas) { this.limiteLinhas = limiteLinhas; }
    public Integer getLinhasMinimas() { return linhasMinimas; }
    public void setLinhasMinimas(Integer linhasMinimas) { this.linhasMinimas = linhasMinimas; }
    public int getPontuacaoMaxima() { return pontuacaoMaxima; }
    public void setPontuacaoMaxima(int pontuacaoMaxima) { this.pontuacaoMaxima = pontuacaoMaxima; }
    public String getRespostaModelo() { return respostaModelo; }
    public void setRespostaModelo(String respostaModelo) { this.respostaModelo = respostaModelo; }
    public String getErrosComuns() { return errosComuns; }
    public void setErrosComuns(String errosComuns) { this.errosComuns = errosComuns; }
    public String getFundamento() { return fundamento; }
    public void setFundamento(String fundamento) { this.fundamento = fundamento; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public int getOrdem() { return ordem; }
    public void setOrdem(int ordem) { this.ordem = ordem; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
