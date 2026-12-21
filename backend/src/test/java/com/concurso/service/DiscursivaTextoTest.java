package com.concurso.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiscursivaTextoTest {

    @Test
    void textoVazioNaoTemLinhas() {
        assertEquals(new DiscursivaTexto.Contagem(0, 0, 0), DiscursivaTexto.contar("  \n\n "));
        assertEquals(0, DiscursivaTexto.contar(null).linhas());
    }

    @Test
    void cadaParagrafoOcupaLinhasInteiras() {
        String cem = "a".repeat(100); // 2 linhas
        String curto = "Um parágrafo curto.";
        DiscursivaTexto.Contagem c = DiscursivaTexto.contar(cem + "\n\n" + curto + "\r\n" + "b".repeat(90));
        assertEquals(2 + 1 + 1, c.linhas());
        assertEquals(1 + 3 + 1, c.palavras());
    }

    @Test
    void contaPalavrasECaracteres() {
        DiscursivaTexto.Contagem c = DiscursivaTexto.contar("Proteção de dados pessoais");
        assertEquals(4, c.palavras());
        assertEquals(26, c.caracteres());
        assertEquals(1, c.linhas());
    }
}
