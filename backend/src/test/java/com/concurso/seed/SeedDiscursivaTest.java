package com.concurso.seed;

import com.concurso.service.DiscursivaTexto;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras do arquivo de temas: o seeder só avisa no log, então o CI é que reprova. */
class SeedDiscursivaTest {

    @Test
    void respostaModeloCabeNaFaixaEPesosFechamAPontuacao() throws Exception {
        try (InputStream in = new ClassPathResource("seed-discursiva.json").getInputStream()) {
            for (JsonNode t : JsonMapper.builder().build().readTree(in)) {
                String codigo = t.get("codigo").asString();
                int linhas = DiscursivaTexto.contar(t.get("respostaModelo").asString()).linhas();
                assertTrue(linhas <= t.get("limiteLinhas").asInt(), codigo + " passa do limite: " + linhas);
                JsonNode minimo = t.get("linhasMinimas");
                if (minimo != null && !minimo.isNull()) {
                    assertTrue(linhas >= minimo.asInt(), codigo + " fica abaixo do mínimo: " + linhas);
                }
                int soma = 0;
                for (JsonNode c : t.get("criterios")) soma += c.get("pontosMax").asInt();
                assertEquals(t.get("pontuacaoMaxima").asInt(), soma, codigo);
            }
        }
    }
}
