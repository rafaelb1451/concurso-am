package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Edital de um certame: dados do concurso (orgao, cargo, banca, datas) e a raiz da arvore de
 * topicos ({@link EditalTopico}). Um edital por certame — o codigo do certame e' a chave publica.
 */
@Entity
@Table(name = "editais")
public class Edital {

    public enum Area { POLICIAL, FISCAL, SAUDE, EDUCACAO, TRIBUNAIS, LEGISLATIVO, PREVIDENCIA, CONSELHOS, ADMINISTRATIVA }

    public enum Escolaridade { MEDIO, SUPERIOR, MEDIO_SUPERIOR }

    /**
     * {@code A_CONFIRMAR}: nao ha data conferida; e' o padrao do seed para nao anunciar inscricao
     * que ninguem verificou. O admin atualiza quando o edital sai.
     */
    public enum Situacao { ABERTO, PREVISTO, AUTORIZADO, ENCERRADO, A_CONFIRMAR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String certame;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 160)
    private String orgao;

    @Column(nullable = false, length = 200)
    private String cargo;

    @Column(length = 40)
    private String banca;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Area area;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Escolaridade escolaridade;

    @Column(length = 2)
    private String uf;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Situacao situacao = Situacao.A_CONFIRMAR;

    @Column(name = "inscricoes_inicio")
    private LocalDate inscricoesInicio;

    @Column(name = "inscricoes_fim")
    private LocalDate inscricoesFim;

    @Column(name = "data_prova")
    private LocalDate dataProva;

    private Integer vagas;

    @Column(length = 80)
    private String remuneracao;

    @Column(name = "link_oficial", length = 300)
    private String linkOficial;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    /** Situacao efetiva hoje: "ABERTO" com prazo vencido vira ENCERRADO na leitura. */
    public Situacao situacaoEm(LocalDate hoje) {
        if (situacao == Situacao.ABERTO && inscricoesFim != null && inscricoesFim.isBefore(hoje)) {
            return Situacao.ENCERRADO;
        }
        if (situacao == Situacao.PREVISTO && inscricoesInicio != null && !inscricoesInicio.isAfter(hoje)
                && (inscricoesFim == null || !inscricoesFim.isBefore(hoje))) {
            return Situacao.ABERTO;
        }
        return situacao;
    }

    public Long getId() { return id; }
    public String getCertame() { return certame; }
    public void setCertame(String certame) { this.certame = certame; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getOrgao() { return orgao; }
    public void setOrgao(String orgao) { this.orgao = orgao; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public String getBanca() { return banca; }
    public void setBanca(String banca) { this.banca = banca; }
    public Area getArea() { return area; }
    public void setArea(Area area) { this.area = area; }
    public Escolaridade getEscolaridade() { return escolaridade; }
    public void setEscolaridade(Escolaridade escolaridade) { this.escolaridade = escolaridade; }
    public String getUf() { return uf; }
    public void setUf(String uf) { this.uf = uf; }
    public Situacao getSituacao() { return situacao; }
    public void setSituacao(Situacao situacao) { this.situacao = situacao; }
    public LocalDate getInscricoesInicio() { return inscricoesInicio; }
    public void setInscricoesInicio(LocalDate inscricoesInicio) { this.inscricoesInicio = inscricoesInicio; }
    public LocalDate getInscricoesFim() { return inscricoesFim; }
    public void setInscricoesFim(LocalDate inscricoesFim) { this.inscricoesFim = inscricoesFim; }
    public LocalDate getDataProva() { return dataProva; }
    public void setDataProva(LocalDate dataProva) { this.dataProva = dataProva; }
    public Integer getVagas() { return vagas; }
    public void setVagas(Integer vagas) { this.vagas = vagas; }
    public String getRemuneracao() { return remuneracao; }
    public void setRemuneracao(String remuneracao) { this.remuneracao = remuneracao; }
    public String getLinkOficial() { return linkOficial; }
    public void setLinkOficial(String linkOficial) { this.linkOficial = linkOficial; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
