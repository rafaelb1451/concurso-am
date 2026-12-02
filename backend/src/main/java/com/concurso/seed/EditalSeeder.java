package com.concurso.seed;

import com.concurso.domain.Concursos;
import com.concurso.domain.Edital;
import com.concurso.repo.EditalRepository;
import com.concurso.service.planejamento.EditalTopicosSync;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.time.Instant;

/**
 * Carrega {@code classpath:editais.json} (dados do concurso) e monta a arvore de topicos de cada
 * edital a partir do banco de questoes. Roda depois das etiquetas de certame (o conteudo de cada
 * certame ja esta completo).
 *
 * <p>Idempotente por certame. Os campos operacionais (situacao, datas, vagas, remuneracao, link)
 * so' sao gravados na criacao: depois quem cuida deles e' o admin, e o boot nao desfaz a edicao.</p>
 */
@Component
@Order(6)
public class EditalSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EditalSeeder.class);

    public record EditalPayload(String certame, String titulo, String orgao, String cargo, String banca,
                                String area, String escolaridade, String uf, String situacao) {
    }

    private final EditalRepository editais;
    private final EditalTopicosSync sync;
    private final ObjectMapper mapper;
    private final ResourceLoader resourceLoader;

    @Value("${concurso.editais.arquivo:classpath:editais.json}")
    private String arquivo;

    public EditalSeeder(EditalRepository editais, EditalTopicosSync sync, ObjectMapper mapper,
                        ResourceLoader resourceLoader) {
        this.editais = editais;
        this.sync = sync;
        this.mapper = mapper;
        this.resourceLoader = resourceLoader;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (arquivo == null || arquivo.isBlank()) {
            return;
        }
        Resource recurso = resourceLoader.getResource(arquivo);
        if (!recurso.exists()) {
            log.info("Seed de editais ausente ({}).", arquivo);
            return;
        }
        EditalPayload[] itens;
        try (InputStream in = recurso.getInputStream()) {
            itens = mapper.readValue(in, EditalPayload[].class);
        }
        int criados = 0;
        int topicos = 0;
        int recusados = 0;
        for (EditalPayload p : itens) {
            try {
                Edital e = aplicar(p);
                if (e.getId() == null) {
                    criados++;
                }
                e = editais.save(e);
                topicos += sync.sincronizar(e).ativos();
            } catch (IllegalArgumentException ex) {
                recusados++;
                log.warn("Edital recusado ({}): {}", p == null ? null : p.certame(), ex.getMessage());
            }
        }
        log.info("Editais: {} no arquivo, {} criados, {} topicos ativos, {} recusados.",
                itens.length, criados, topicos, recusados);
    }

    Edital aplicar(EditalPayload p) {
        String certame = Concursos.normalizar(p.certame());
        if (!Concursos.valido(certame)) {
            throw new IllegalArgumentException("certame invalido");
        }
        Edital e = editais.findByCertame(certame).orElse(null);
        boolean novo = e == null;
        if (novo) {
            e = new Edital();
            e.setCertame(certame);
            e.setSituacao(p.situacao() == null ? Edital.Situacao.A_CONFIRMAR : Edital.Situacao.valueOf(p.situacao()));
        }
        e.setTitulo(limitar(obrigatorio(p.titulo(), "titulo"), 200));
        e.setOrgao(limitar(obrigatorio(p.orgao(), "orgao"), 160));
        e.setCargo(limitar(obrigatorio(p.cargo(), "cargo"), 200));
        e.setBanca(p.banca() == null || p.banca().isBlank() ? null : limitar(p.banca(), 40));
        e.setArea(Edital.Area.valueOf(obrigatorio(p.area(), "area")));
        e.setEscolaridade(Edital.Escolaridade.valueOf(obrigatorio(p.escolaridade(), "escolaridade")));
        e.setUf(p.uf() == null || p.uf().isBlank() ? null : p.uf().trim().toUpperCase().substring(0, 2));
        e.setAtualizadoEm(Instant.now());
        return e;
    }

    private static String obrigatorio(String v, String campo) {
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException(campo + " vazio");
        }
        return v.trim();
    }

    private static String limitar(String v, int max) {
        return v.length() <= max ? v : v.substring(0, max);
    }
}
