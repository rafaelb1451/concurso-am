package com.concurso.service.planejamento;

import java.text.Normalizer;
import java.util.Locale;

/** Chave estavel de topico: "materia/assunto" em slug, no maximo 200 caracteres. */
public final class ChaveTopico {

    public static final int TAMANHO_MAXIMO = 200;

    private ChaveTopico() {
    }

    public static String de(String materia, String assunto) {
        String chave = slug(materia) + "/" + slug(assunto);
        return chave.length() <= TAMANHO_MAXIMO ? chave : chave.substring(0, TAMANHO_MAXIMO);
    }

    static String slug(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
    }

    /** Aceita so' o formato gerado aqui (protege as consultas de entrada arbitraria). */
    public static boolean valida(String chave) {
        return chave != null && chave.length() <= TAMANHO_MAXIMO && chave.matches("[a-z0-9-]+/[a-z0-9-]*");
    }
}
