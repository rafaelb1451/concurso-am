package com.concurso.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/** Contratos da API do treino de discursiva ({@code /api/discursiva/**}). */
public final class DtosDiscursiva {

    private DtosDiscursiva() {
    }

    /** Situação do aluno: plano, limite semanal (nulo = sem limite) e se a correção por IA está no plano. */
    public record AcessoView(String plano, Integer limiteSemanal, long enviadasSemana,
                             Integer restantesSemana, boolean correcaoIa, int caracteresPorLinha,
                             int maxCaracteres) {
    }

    public record CertameView(String certame, int temas, int redacoes, int situacoes, boolean liberado) {
    }

    public record TemaResumoView(Long id, String codigo, String certame, String tipo, String formacao,
                                 String materia, String assunto, String titulo, int limiteLinhas,
                                 Integer linhasMinimas,
                                 int pontuacaoMaxima, long tentativas, Integer melhorNota,
                                 boolean temRascunho) {
    }

    /** Tema para escrever: o espelho (critérios, modelo, fundamento) não vai junto. */
    public record TemaView(TemaResumoView tema, String enunciado, RespostaView rascunho) {
    }

    public record CriterioView(Long id, int ordem, String nome, String descricao, int pontosMax) {
    }

    public record EspelhoView(List<CriterioView> criterios, String respostaModelo,
                              List<String> errosComuns, String fundamento) {
    }

    public record NotaView(Long criterioId, int nota) {
    }

    public record RespostaResumoView(Long id, Long temaId, String temaTitulo, String certame, String tipo,
                                     String status, int linhas, int caracteres, int palavras,
                                     Integer tempoSegundos, Instant criadaEm, Instant enviadaEm,
                                     Integer notaTotal, int pontuacaoMaxima) {
    }

    /** Resposta completa. {@code espelho} só existe depois do envio. */
    public record RespostaView(RespostaResumoView resumo, String texto, int limiteLinhas,
                               Integer linhasMinimas,
                               List<NotaView> notas, String correcaoIa, Instant correcaoIaEm,
                               EspelhoView espelho) {
    }

    public record TextoRequest(@NotNull @Size(max = 12000) String texto, Integer tempoSegundos) {
    }

    public record NotaRequest(@NotNull Long criterioId, @NotNull Integer nota) {
    }

    public record AutoavaliacaoRequest(@NotNull @Size(max = 30) List<NotaRequest> notas) {
    }
}
