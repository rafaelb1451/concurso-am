package com.concurso.seo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Textos editoriais das paginas publicas (materias, editais, bancas) e dados institucionais
 * (responsaveis e e-mail de contato). Os textos ficam em {@code seo-textos.json}; nada aqui
 * traz gabarito ou comentario de questao.
 */
@Component
public class SeoTextos {

    public record Materia(String intro, String cai, String estudar) {
    }

    private final Map<String, Materia> materias = new HashMap<>();
    private final Map<String, String> editais = new HashMap<>();
    private final Map<String, String> bancas = new HashMap<>();

    private final String contatoEmail;
    private final String editorNome;
    private final String editorFuncao;
    private final String editorFormacao;
    private final String juridicoNome;
    private final String juridicoFuncao;
    private final String juridicoOab;

    public SeoTextos(ObjectMapper mapper,
                     @Value("${concurso.site.contato-email:contato@qbconcurso.com.br}") String contatoEmail,
                     @Value("${concurso.editorial.nome:Marineide Ferreira Brito}") String editorNome,
                     @Value("${concurso.editorial.funcao:Responsável editorial}") String editorFuncao,
                     @Value("${concurso.editorial.formacao:mestre em educação}") String editorFormacao,
                     @Value("${concurso.editorial.juridico-nome:Renê Vieira Peres Neto}") String juridicoNome,
                     @Value("${concurso.editorial.juridico-funcao:Advogado, responsável pela revisão jurídica}") String juridicoFuncao,
                     @Value("${concurso.editorial.juridico-oab:}") String juridicoOab) {
        this.contatoEmail = contatoEmail;
        this.editorNome = editorNome;
        this.editorFuncao = editorFuncao;
        this.editorFormacao = editorFormacao;
        this.juridicoNome = juridicoNome;
        this.juridicoFuncao = juridicoFuncao;
        this.juridicoOab = juridicoOab;
        try (InputStream in = new ClassPathResource("seo-textos.json").getInputStream()) {
            JsonNode raiz = mapper.readTree(in);
            raiz.get("materias").properties().forEach(e -> materias.put(e.getKey(), new Materia(
                    e.getValue().get("intro").asString(), e.getValue().get("cai").asString(),
                    e.getValue().get("estudar").asString())));
            raiz.get("editais").properties().forEach(e -> editais.put(e.getKey(), e.getValue().asString()));
            raiz.get("bancas").properties().forEach(e -> bancas.put(e.getKey(), e.getValue().asString()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Optional<Materia> materia(String slug) {
        return Optional.ofNullable(materias.get(slug));
    }

    public Optional<String> edital(String certame) {
        return Optional.ofNullable(editais.get(certame == null ? "" : certame.toUpperCase(java.util.Locale.ROOT)));
    }

    public Optional<String> banca(String banca) {
        return Optional.ofNullable(banca == null ? null : bancas.get(banca.toUpperCase(java.util.Locale.ROOT)));
    }

    public java.util.Set<String> slugsComTexto() {
        return materias.keySet();
    }

    public String contatoEmail() { return contatoEmail; }
    public String editorNome() { return editorNome; }
    public String editorFuncao() { return editorFuncao; }
    public String editorFormacao() { return editorFormacao; }
    public String juridicoNome() { return juridicoNome; }
    public String juridicoFuncao() { return juridicoFuncao; }
    public String juridicoOab() { return juridicoOab; }
}
