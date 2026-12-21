package com.concurso.service;

/**
 * Contagem do texto discursivo.
 *
 * <p>Na prova manuscrita o limite é em linhas da folha. No teclado não há folha, então a linha é
 * estimada: cada parágrafo (quebra de linha digitada) ocupa {@code ceil(caracteres / 90)} linhas,
 * e parágrafo vazio não conta. O frontend usa a mesma conta ({@code discursiva.ts}) só para
 * mostrar o contador; quem vale é esta, calculada de novo no servidor.</p>
 */
public final class DiscursivaTexto {

    /** Média de caracteres (com espaços) de uma linha da folha de texto definitivo. */
    public static final int CARACTERES_POR_LINHA = 90;

    /** Teto de segurança do texto aceito pela API (bem acima de qualquer limite de linhas). */
    public static final int MAX_CARACTERES = 6000;

    public record Contagem(int linhas, int caracteres, int palavras) {
    }

    private DiscursivaTexto() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("\r\n", "\n").replace('\r', '\n').stripTrailing();
    }

    public static Contagem contar(String texto) {
        String t = normalizar(texto);
        int linhas = 0;
        int palavras = 0;
        for (String paragrafo : t.split("\n", -1)) {
            String p = paragrafo.strip();
            if (p.isEmpty()) {
                continue;
            }
            linhas += (p.length() + CARACTERES_POR_LINHA - 1) / CARACTERES_POR_LINHA;
            palavras += p.split("\\s+").length;
        }
        return new Contagem(linhas, t.length(), palavras);
    }
}
