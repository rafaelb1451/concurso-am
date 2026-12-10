package com.concurso.seo;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Confere o arquivo real: um slug errado aqui vira 404 ou redirecionamento para a disciplina errada. */
class MateriaisUnificadosTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void cadaPaginaReuneMateriaisQueExistemESoUmaVez() throws Exception {
        Set<String> existentes = new HashSet<>();
        try (var in = new DefaultResourceLoader().getResource("classpath:materiais.json").getInputStream()) {
            for (JsonNode m : mapper.readTree(in)) {
                existentes.add(m.get("slug").asString());
            }
        }
        var unificados = new MateriaisUnificados(new DefaultResourceLoader(), mapper,
                "classpath:materiais-unificados.json");
        assertFalse(unificados.todas().isEmpty());

        Set<String> reunidos = new HashSet<>();
        Set<String> slugs = new HashSet<>();
        Set<String> paragrafos = new HashSet<>();
        for (MateriaisUnificados.Pagina p : unificados.todas()) {
            assertTrue(slugs.add(p.slug()), "slug repetido: " + p.slug());
            assertFalse(existentes.contains(p.slug()), "endereco ja' usado por um material: " + p.slug());
            assertTrue(p.reune().size() >= 2, p.slug());
            for (String antigo : p.reune()) {
                assertTrue(existentes.contains(antigo), "material inexistente: " + antigo);
                assertTrue(reunidos.add(antigo), "material em duas paginas: " + antigo);
                assertEquals(p.slug(), unificados.substituta(antigo).orElseThrow().slug());
            }
            assertTrue(p.resumo().length() <= 155, "descricao cortada: " + p.slug());
            for (MateriaisUnificados.Secao s : p.secoes()) {
                assertFalse(s.paragrafos().isEmpty(), p.slug() + ": " + s.titulo());
                for (String texto : s.paragrafos()) {
                    assertTrue(texto.startsWith("**"), texto);
                    assertTrue(paragrafos.add(texto), "paragrafo repetido: " + texto);
                }
            }
        }
    }
}
