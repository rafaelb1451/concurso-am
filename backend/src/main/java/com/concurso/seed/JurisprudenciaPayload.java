package com.concurso.seed;

/**
 * Formato de {@code seed-jurisprudencia.json}: array de objetos gerado de fonte oficial por
 * {@code tools/gerar-seed-jurisprudencia.mjs}. Os campos opcionais (materia, situacao,
 * dataAprovacaoPublicacao, fonteUrl, observacoes) podem vir nulos.
 */
public record JurisprudenciaPayload(
        String tribunal,
        String tipo,
        String numeroTema,
        String materia,
        String enunciado,
        String situacao,
        String dataAprovacaoPublicacao,
        String fonteUrl,
        String observacoes,
        Boolean maisCobrada,
        Integer ano
) {
}
