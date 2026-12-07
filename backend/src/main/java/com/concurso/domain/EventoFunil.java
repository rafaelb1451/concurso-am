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
 * Passo anônimo do funil de conversão (visita, prática grátis, planos, checkout).
 *
 * <p>Não guarda IP, e-mail nem usuário: {@code visitante} é um id aleatório do navegador, só para
 * contar pessoas distintas em vez de cliques. Cadastro e pagamento saem das tabelas próprias.</p>
 */
@Entity
@Table(name = "eventos_funil", indexes = @Index(name = "idx_eventos_funil_criado", columnList = "criado_em, tipo"))
public class EventoFunil {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String tipo;

    @Column(nullable = false, length = 36)
    private String visitante;

    @Column(length = 60)
    private String origem;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    public EventoFunil() {
    }

    public EventoFunil(String tipo, String visitante, String origem) {
        this.tipo = tipo;
        this.visitante = visitante;
        this.origem = origem;
    }

    public Long getId() { return id; }
    public String getTipo() { return tipo; }
    public String getVisitante() { return visitante; }
    public String getOrigem() { return origem; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
}
