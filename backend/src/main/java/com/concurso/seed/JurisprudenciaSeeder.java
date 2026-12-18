package com.concurso.seed;

import com.concurso.domain.Jurisprudencia;
import com.concurso.repo.JurisprudenciaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Carrega a jurisprudencia dos tribunais superiores a partir de
 * {@code classpath:seed-jurisprudencia.json} (gerado por
 * {@code tools/gerar-seed-jurisprudencia.mjs}).
 *
 * <p>Idempotente <b>pela chave (tribunal, tipo, numero_tema)</b>: registro que ja' existe
 * tem os campos atualizados em vez de duplicar; reiniciar o app nao duplica. O arquivo e'
 * opcional — sem ele o boot segue normalmente (os endpoints respondem lista vazia).</p>
 *
 * <p>Sao milhares de registros: os existentes sao carregados de uma vez num mapa pela
 * chave (sem um {@code find} por registro) e so' os novos/alterados sao salvos, numa
 * transacao so'.</p>
 */
@Component
@Order(7)
public class JurisprudenciaSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(JurisprudenciaSeeder.class);

    private final JurisprudenciaRepository jurisprudencias;
    private final ObjectMapper mapper;
    private final ResourceLoader resourceLoader;

    @Value("${concurso.jurisprudencia.arquivo:classpath:seed-jurisprudencia.json}")
    private String arquivoJurisprudencia;

    public JurisprudenciaSeeder(JurisprudenciaRepository jurisprudencias, ObjectMapper mapper,
                                ResourceLoader resourceLoader) {
        this.jurisprudencias = jurisprudencias;
        this.mapper = mapper;
        this.resourceLoader = resourceLoader;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (arquivoJurisprudencia == null || arquivoJurisprudencia.isBlank()) {
            log.info("Seed de jurisprudencia desativado (concurso.jurisprudencia.arquivo vazio).");
            return;
        }

        Resource recurso = resourceLoader.getResource(arquivoJurisprudencia);
        if (!recurso.exists()) {
            log.info("Seed de jurisprudencia ausente ({}); nada a carregar.", arquivoJurisprudencia);
            return;
        }

        JurisprudenciaPayload[] itens;
        try (InputStream in = recurso.getInputStream()) {
            itens = mapper.readValue(in, JurisprudenciaPayload[].class);
        }
        if (itens == null) {
            return;
        }

        // Valida e deduplica o arquivo pela chave (o ultimo vence), antes de tocar o banco.
        Map<String, Jurisprudencia> doArquivo = new LinkedHashMap<>();
        int ignorados = 0;
        for (int i = 0; i < itens.length; i++) {
            Jurisprudencia registro = converter(itens[i], i + 1);
            if (registro == null) {
                ignorados++;
                continue;
            }
            if (doArquivo.put(chave(registro), registro) != null) {
                log.warn("Jurisprudencia #{} duplicada no arquivo ({} {} {}); vale a ultima.",
                        i + 1, registro.getTribunal(), registro.getTipo(), registro.getNumeroTema());
                ignorados++;
            }
        }

        Map<String, Jurisprudencia> existentes = new HashMap<>();
        for (Jurisprudencia existente : jurisprudencias.findAll()) {
            existentes.put(chave(existente), existente);
        }

        List<Jurisprudencia> paraSalvar = new ArrayList<>();
        int criados = 0;
        int atualizados = 0;
        for (Jurisprudencia registro : doArquivo.values()) {
            Jurisprudencia existente = existentes.get(chave(registro));
            if (existente == null) {
                paraSalvar.add(registro);
                criados++;
            } else if (atualizar(existente, registro)) {
                existente.setAtualizadoEm(Instant.now());
                paraSalvar.add(existente);
                atualizados++;
            }
        }
        if (!paraSalvar.isEmpty()) {
            jurisprudencias.saveAll(paraSalvar);
        }
        log.info("Jurisprudencias: {} criadas, {} atualizadas, {} ignoradas de {}.",
                criados, atualizados, ignorados, recurso.getFilename());
    }

    /** Chave logica do registro, insensivel a caixa de tribunal/tipo/numero. */
    private static String chave(Jurisprudencia j) {
        return j.getTribunal().toLowerCase(Locale.ROOT) + '|'
                + j.getTipo().toLowerCase(Locale.ROOT) + '|'
                + j.getNumeroTema().toLowerCase(Locale.ROOT);
    }

    /**
     * Valida e normaliza um item. Item invalido e' ignorado (com aviso), sem derrubar o
     * restante do arquivo — mesma filosofia do MaterialSeeder.
     */
    private Jurisprudencia converter(JurisprudenciaPayload p, int posicao) {
        if (p == null) {
            log.warn("Jurisprudencia #{} ignorada: item nulo.", posicao);
            return null;
        }
        String tribunal = limpar(p.tribunal());
        String tipo = limpar(p.tipo());
        String numeroTema = limpar(p.numeroTema());
        String enunciado = limpar(p.enunciado());
        if (tribunal == null || tribunal.length() > 10
                || tipo == null || tipo.length() > 40
                || numeroTema == null || numeroTema.length() > 20
                || enunciado == null) {
            log.warn("Jurisprudencia #{} ignorada: tribunal/tipo/numeroTema/enunciado invalido "
                    + "('{}', '{}', '{}').", posicao, p.tribunal(), p.tipo(), p.numeroTema());
            return null;
        }

        Jurisprudencia registro = new Jurisprudencia();
        registro.setTribunal(tribunal.toUpperCase(Locale.ROOT));
        registro.setTipo(tipo.toLowerCase(Locale.ROOT));
        registro.setNumeroTema(numeroTema);
        registro.setMateria(truncar(limpar(p.materia()), 200));
        registro.setEnunciado(enunciado);
        // Situacao e data preservadas como vieram da fonte (so' apara as pontas).
        registro.setSituacao(truncar(limpar(p.situacao()), 120));
        registro.setDataAprovacaoPublicacao(truncar(limpar(p.dataAprovacaoPublicacao()), 40));
        registro.setFonteUrl(truncar(limpar(p.fonteUrl()), 300));
        registro.setObservacoes(limpar(p.observacoes()));
        registro.setMaisCobrada(Boolean.TRUE.equals(p.maisCobrada()));
        registro.setAno(p.ano());
        registro.setAtualizadoEm(Instant.now());
        return registro;
    }

    /** Copia os campos editaveis do payload para a entidade existente; devolve se algo mudou. */
    private static boolean atualizar(Jurisprudencia destino, Jurisprudencia origem) {
        boolean mudou = false;
        if (!Objects.equals(destino.getMateria(), origem.getMateria())) {
            destino.setMateria(origem.getMateria());
            mudou = true;
        }
        if (!Objects.equals(destino.getEnunciado(), origem.getEnunciado())) {
            destino.setEnunciado(origem.getEnunciado());
            mudou = true;
        }
        if (!Objects.equals(destino.getSituacao(), origem.getSituacao())) {
            destino.setSituacao(origem.getSituacao());
            mudou = true;
        }
        if (!Objects.equals(destino.getDataAprovacaoPublicacao(), origem.getDataAprovacaoPublicacao())) {
            destino.setDataAprovacaoPublicacao(origem.getDataAprovacaoPublicacao());
            mudou = true;
        }
        if (!Objects.equals(destino.getFonteUrl(), origem.getFonteUrl())) {
            destino.setFonteUrl(origem.getFonteUrl());
            mudou = true;
        }
        if (!Objects.equals(destino.getObservacoes(), origem.getObservacoes())) {
            destino.setObservacoes(origem.getObservacoes());
            mudou = true;
        }
        if (destino.isMaisCobrada() != origem.isMaisCobrada()) {
            destino.setMaisCobrada(origem.isMaisCobrada());
            mudou = true;
        }
        if (!Objects.equals(destino.getAno(), origem.getAno())) {
            destino.setAno(origem.getAno());
            mudou = true;
        }
        return mudou;
    }

    private static String limpar(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.strip();
        return texto.isEmpty() ? null : texto;
    }

    private static String truncar(String valor, int maximo) {
        if (valor == null || valor.length() <= maximo) {
            return valor;
        }
        return valor.substring(0, maximo).strip();
    }
}
