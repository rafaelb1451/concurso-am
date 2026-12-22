package com.concurso.seed;

import java.util.List;

/** Formato de {@code seed-discursiva.json}: um tema com seu espelho de correção. */
public record DiscursivaPayload(
        String codigo,
        String certame,
        String tipo,
        String formacao,
        String materia,
        String assunto,
        String titulo,
        String enunciado,
        Integer limiteLinhas,
        Integer linhasMinimas,
        Integer pontuacaoMaxima,
        String respostaModelo,
        List<String> errosComuns,
        String fundamento,
        Integer ordem,
        Boolean ativo,
        List<Criterio> criterios) {

    public record Criterio(String nome, String descricao, Integer pontosMax) {
    }
}
