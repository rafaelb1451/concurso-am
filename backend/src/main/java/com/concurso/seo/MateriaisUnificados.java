package com.concurso.seo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Uma pagina publica por disciplina no lugar dos resumos quase iguais de cada certame.
 *
 * <p>So muda o site publico: o aluno continua vendo, no app, o material do certame dele
 * ({@code materiais.json}). Os enderecos listados em {@code reune} respondem 301 para a pagina
 * unificada, e o sitemap e as listas apontam direto para ela.</p>
 */
@Component
public class MateriaisUnificados {

    private final Map<String, Pagina> porSlug = new LinkedHashMap<>();
    private final Map<String, Pagina> porSlugAntigo = new LinkedHashMap<>();

    public MateriaisUnificados(ResourceLoader recursos, ObjectMapper mapper,
                               @Value("${concurso.materiais.unificados:classpath:materiais-unificados.json}")
                               String arquivo) throws IOException {
        if (arquivo.isBlank()) {
            return;
        }
        Resource recurso = recursos.getResource(arquivo);
        try (InputStream in = recurso.getInputStream()) {
            for (Pagina p : mapper.readValue(in, new TypeReference<List<Pagina>>() { })) {
                porSlug.put(p.slug(), p);
                p.reune().forEach(antigo -> porSlugAntigo.put(antigo, p));
            }
        }
    }

    public List<Pagina> todas() {
        return List.copyOf(porSlug.values());
    }

    public Optional<Pagina> pagina(String slug) {
        return Optional.ofNullable(porSlug.get(slug));
    }

    /** Pagina que substitui, no site publico, o material de um certame. */
    public Optional<Pagina> substituta(String slugAntigo) {
        return Optional.ofNullable(porSlugAntigo.get(slugAntigo));
    }

    /** {@code materia}: slug da pagina de questoes correspondente em /materias. */
    public record Pagina(String slug, String titulo, String resumo, String materia, LocalDate atualizadoEm,
                         List<String> reune, List<Secao> secoes) {
    }

    public record Secao(String titulo, List<String> paragrafos) {
    }
}
