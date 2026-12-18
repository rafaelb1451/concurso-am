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

/**
 * Enunciado de jurisprudencia de tribunal superior (sumula, sumula vinculante, tese de
 * repercussao geral, tese de recurso repetitivo, orientacao jurisprudencial ou tese de IRR).
 *
 * <p>Conteudo de referencia, somente leitura: entra pelo seed
 * {@code seed-jurisprudencia.json} (gerado de fonte oficial por
 * {@code tools/gerar-seed-jurisprudencia.mjs}) e e' identificado pela chave
 * {@code (tribunal, tipo, numero_tema)}.</p>
 *
 * <p>{@code situacao} guarda o texto como veio da fonte (ex.: {@code vigente},
 * {@code cancelada}, {@code "Ha; Transito em Julgado"}): os valores variam por tribunal e
 * nao viram enum para nao perder informacao. {@code dataAprovacaoPublicacao} tambem e'
 * texto, porque os formatos variam no dataset ({@code 2007-06-06},
 * {@code 2016-06-03T03:00:00-03} etc.).</p>
 */
@Entity
@Table(name = "jurisprudencias",
        uniqueConstraints = @UniqueConstraint(name = "uk_jurisprudencias_chave",
                columnNames = {"tribunal", "tipo", "numero_tema"}),
        indexes = {
                @Index(name = "idx_jurisprudencias_tribunal_tipo", columnList = "tribunal, tipo"),
                @Index(name = "idx_jurisprudencias_materia", columnList = "materia"),
                @Index(name = "idx_jurisprudencias_situacao", columnList = "situacao")
        })
public class Jurisprudencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tribunal de origem (ex.: STF, STJ, TST, TSE, STM). */
    @Column(nullable = false, length = 10)
    private String tribunal;

    /** sumula_vinculante, sumula, tese_repercussao_geral, tese_repetitivo,
     *  orientacao_jurisprudencial ou tese_irr. */
    @Column(nullable = false, length = 40)
    private String tipo;

    /** Numero da sumula/tema/OJ como texto (pode nao ser so' digitos). */
    @Column(name = "numero_tema", nullable = false, length = 20)
    private String numeroTema;

    /** Materia/assunto da fonte; nem todo registro traz. */
    @Column(length = 200)
    private String materia;

    /** Texto integral do enunciado/tese. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String enunciado;

    /** Situacao como veio da fonte, sem normalizar (ver javadoc da classe). */
    @Column(length = 120)
    private String situacao;

    /** Data de aprovacao/publicacao como texto (formatos variam na fonte). */
    @Column(name = "data_aprovacao_publicacao", length = 40)
    private String dataAprovacaoPublicacao;

    /** URL da fonte oficial do enunciado. */
    @Column(name = "fonte_url", length = 300)
    private String fonteUrl;

    /** Observacoes da fonte (ex.: relacao com outro tema, cancelamento). */
    @Column(columnDefinition = "TEXT")
    private String observacoes;

    /** Vigente e dos assuntos mais cobrados em concurso: so' estes aparecem na consulta do aluno. */
    @Column(name = "mais_cobrada", nullable = false, columnDefinition = "boolean default false")
    private boolean maisCobrada;

    /** Ano de aprovacao/publicacao do enunciado; nulo quando a fonte nao traz a data. */
    private Integer ano;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTribunal() { return tribunal; }
    public void setTribunal(String tribunal) { this.tribunal = tribunal; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getNumeroTema() { return numeroTema; }
    public void setNumeroTema(String numeroTema) { this.numeroTema = numeroTema; }

    public String getMateria() { return materia; }
    public void setMateria(String materia) { this.materia = materia; }

    public String getEnunciado() { return enunciado; }
    public void setEnunciado(String enunciado) { this.enunciado = enunciado; }

    public String getSituacao() { return situacao; }
    public void setSituacao(String situacao) { this.situacao = situacao; }

    public String getDataAprovacaoPublicacao() { return dataAprovacaoPublicacao; }
    public void setDataAprovacaoPublicacao(String dataAprovacaoPublicacao) {
        this.dataAprovacaoPublicacao = dataAprovacaoPublicacao;
    }

    public String getFonteUrl() { return fonteUrl; }
    public void setFonteUrl(String fonteUrl) { this.fonteUrl = fonteUrl; }

    public String getObservacoes() { return observacoes; }
    public void setObservacoes(String observacoes) { this.observacoes = observacoes; }

    public boolean isMaisCobrada() { return maisCobrada; }
    public void setMaisCobrada(boolean maisCobrada) { this.maisCobrada = maisCobrada; }

    public Integer getAno() { return ano; }
    public void setAno(Integer ano) { this.ano = ano; }

    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
