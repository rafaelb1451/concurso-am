package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Rotina declarada pelo aluno para um edital: minutos por dia da semana, tamanho do bloco e o
 * modo (cronograma semanal ou ciclo de estudos). Um plano ativo por aluno. O cronograma nao e'
 * gravado: e' recalculado a partir do plano, do progresso e das revisoes (sempre coerente).
 */
@Entity
@Table(name = "planos_estudo",
        uniqueConstraints = @UniqueConstraint(name = "uk_planos_estudo_usuario", columnNames = "usuario_id"))
public class PlanoEstudo {

    public enum Modo { SEMANAL, CICLO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "edital_id", nullable = false)
    private Long editalId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Modo modo = Modo.SEMANAL;

    @Column(name = "min_seg", nullable = false) private int minSeg;
    @Column(name = "min_ter", nullable = false) private int minTer;
    @Column(name = "min_qua", nullable = false) private int minQua;
    @Column(name = "min_qui", nullable = false) private int minQui;
    @Column(name = "min_sex", nullable = false) private int minSex;
    @Column(name = "min_sab", nullable = false) private int minSab;
    @Column(name = "min_dom", nullable = false) private int minDom;

    @Column(name = "bloco_minutos", nullable = false)
    private int blocoMinutos = 60;

    /** Posicao atual no ciclo de estudos (modo CICLO). */
    @Column(name = "ciclo_posicao", nullable = false)
    private int cicloPosicao;

    @Column(name = "lembrete_email", nullable = false)
    private boolean lembreteEmail;

    /** Ultimo dia em que o lembrete foi enviado (evita duplicar se o job rodar duas vezes). */
    @Column(name = "ultimo_lembrete")
    private LocalDate ultimoLembrete;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm = Instant.now();

    /** Minutos disponiveis no dia da semana informado. */
    public int minutos(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> minSeg;
            case TUESDAY -> minTer;
            case WEDNESDAY -> minQua;
            case THURSDAY -> minQui;
            case FRIDAY -> minSex;
            case SATURDAY -> minSab;
            case SUNDAY -> minDom;
        };
    }

    /** Minutos de segunda (indice 0) a domingo (indice 6). */
    public int[] minutosSemana() {
        return new int[] {minSeg, minTer, minQua, minQui, minSex, minSab, minDom};
    }

    public void setMinutosSemana(int[] m) {
        if (m == null || m.length != 7) {
            throw new IllegalArgumentException("Informe os minutos dos 7 dias da semana.");
        }
        minSeg = m[0]; minTer = m[1]; minQua = m[2]; minQui = m[3]; minSex = m[4]; minSab = m[5]; minDom = m[6];
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getEditalId() { return editalId; }
    public void setEditalId(Long editalId) { this.editalId = editalId; }
    public Modo getModo() { return modo; }
    public void setModo(Modo modo) { this.modo = modo; }
    public int getBlocoMinutos() { return blocoMinutos; }
    public void setBlocoMinutos(int blocoMinutos) { this.blocoMinutos = blocoMinutos; }
    public int getCicloPosicao() { return cicloPosicao; }
    public void setCicloPosicao(int cicloPosicao) { this.cicloPosicao = cicloPosicao; }
    public boolean isLembreteEmail() { return lembreteEmail; }
    public void setLembreteEmail(boolean lembreteEmail) { this.lembreteEmail = lembreteEmail; }
    public LocalDate getUltimoLembrete() { return ultimoLembrete; }
    public void setUltimoLembrete(LocalDate ultimoLembrete) { this.ultimoLembrete = ultimoLembrete; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
    public void setAtualizadoEm(Instant atualizadoEm) { this.atualizadoEm = atualizadoEm; }
}
