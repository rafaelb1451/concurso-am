package com.concurso.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Resposta do aluno a um tema: rascunho ou texto enviado, com a autoavaliação.
 *
 * <p>O texto é dado pessoal do aluno. Só o dono lê, e a exclusão da conta apaga tudo.</p>
 */
@Entity
@Table(name = "discursiva_respostas", indexes = {
        @Index(name = "idx_discursiva_respostas_usuario_tema", columnList = "usuario_id, tema_id"),
        @Index(name = "idx_discursiva_respostas_usuario_envio", columnList = "usuario_id, status, enviada_em")
})
public class DiscursivaResposta {

    public static final String RASCUNHO = "RASCUNHO";
    public static final String ENVIADA = "ENVIADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "tema_id", nullable = false)
    private Long temaId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String texto = "";

    @Column(nullable = false)
    private int linhas;

    @Column(nullable = false)
    private int caracteres;

    @Column(nullable = false)
    private int palavras;

    @Column(nullable = false, length = 12)
    private String status = RASCUNHO;

    @Column(name = "tempo_segundos")
    private Integer tempoSegundos;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm = Instant.now();

    @Column(name = "atualizada_em", nullable = false)
    private Instant atualizadaEm = Instant.now();

    @Column(name = "enviada_em")
    private Instant enviadaEm;

    @Column(name = "nota_total")
    private Integer notaTotal;

    @Column(name = "autoavaliada_em")
    private Instant autoavaliadaEm;

    @Column(name = "correcao_ia", columnDefinition = "TEXT")
    private String correcaoIa;

    @Column(name = "correcao_ia_em")
    private Instant correcaoIaEm;

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Long getTemaId() { return temaId; }
    public void setTemaId(Long temaId) { this.temaId = temaId; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public int getLinhas() { return linhas; }
    public void setLinhas(int linhas) { this.linhas = linhas; }
    public int getCaracteres() { return caracteres; }
    public void setCaracteres(int caracteres) { this.caracteres = caracteres; }
    public int getPalavras() { return palavras; }
    public void setPalavras(int palavras) { this.palavras = palavras; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getTempoSegundos() { return tempoSegundos; }
    public void setTempoSegundos(Integer tempoSegundos) { this.tempoSegundos = tempoSegundos; }
    public Instant getCriadaEm() { return criadaEm; }
    public void setCriadaEm(Instant criadaEm) { this.criadaEm = criadaEm; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public void setAtualizadaEm(Instant atualizadaEm) { this.atualizadaEm = atualizadaEm; }
    public Instant getEnviadaEm() { return enviadaEm; }
    public void setEnviadaEm(Instant enviadaEm) { this.enviadaEm = enviadaEm; }
    public Integer getNotaTotal() { return notaTotal; }
    public void setNotaTotal(Integer notaTotal) { this.notaTotal = notaTotal; }
    public Instant getAutoavaliadaEm() { return autoavaliadaEm; }
    public void setAutoavaliadaEm(Instant autoavaliadaEm) { this.autoavaliadaEm = autoavaliadaEm; }
    public String getCorrecaoIa() { return correcaoIa; }
    public void setCorrecaoIa(String correcaoIa) { this.correcaoIa = correcaoIa; }
    public Instant getCorrecaoIaEm() { return correcaoIaEm; }
    public void setCorrecaoIaEm(Instant correcaoIaEm) { this.correcaoIaEm = correcaoIaEm; }
}
