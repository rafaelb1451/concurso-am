package com.concurso.service;

import com.concurso.domain.Jurisprudencia;
import com.concurso.repo.JurisprudenciaRepository;
import com.concurso.web.Dtos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Consulta (somente leitura) a jurisprudencia dos tribunais superiores. */
@Service
public class JurisprudenciaService {

    /** Tamanho de pagina padrao e teto, para a lista nao virar despejo da tabela. */
    static final int TAMANHO_PADRAO = 20;
    static final int TAMANHO_MAXIMO = 100;

    /** Teto de cartoes da vitrine. */
    static final int VITRINE_MAXIMO = 30;

    private final JurisprudenciaRepository jurisprudencias;

    public JurisprudenciaService(JurisprudenciaRepository jurisprudencias) {
        this.jurisprudencias = jurisprudencias;
    }

    /**
     * Lista paginada. Filtros exatos case-insensitive; {@code q} busca no enunciado, no
     * numero do tema e na materia. Pagina base 0; tamanho fora da faixa e' ajustado
     * (clamp) em vez de recusado.
     */
    @Transactional(readOnly = true)
    public Dtos.JurisprudenciaPaginaView listar(String tribunal, String tipo, String materia,
                                                String situacao, String q,
                                                Integer ano, int pagina, int tamanho) {
        int paginaSegura = Math.max(0, pagina);
        int tamanhoSeguro = tamanho < 1 ? TAMANHO_PADRAO : Math.min(tamanho, TAMANHO_MAXIMO);
        Page<Jurisprudencia> resultado = jurisprudencias.buscar(
                ano == null ? 0 : ano, filtro(tribunal), filtro(tipo), filtro(materia), filtro(situacao),
                busca(q), PageRequest.of(paginaSegura, tamanhoSeguro));
        return new Dtos.JurisprudenciaPaginaView(
                resultado.getContent().stream().map(JurisprudenciaService::view).toList(),
                resultado.getTotalElements(),
                paginaSegura,
                tamanhoSeguro,
                resultado.getTotalPages());
    }

    /** Amostra aleatoria das mais cobradas; quantidade fora de 1..30 e' ajustada. */
    @Transactional(readOnly = true)
    public List<Dtos.JurisprudenciaView> vitrine(int quantidade) {
        int limite = Math.max(1, Math.min(quantidade, VITRINE_MAXIMO));
        List<Long> ids = new ArrayList<>(jurisprudencias.idsMaisCobradas());
        Collections.shuffle(ids);
        List<Long> sorteados = ids.subList(0, Math.min(limite, ids.size()));
        // findAllById nao garante ordem: remonta na ordem do sorteio
        Map<Long, Jurisprudencia> porId = jurisprudencias.findAllById(sorteados).stream()
                .collect(Collectors.toMap(Jurisprudencia::getId, Function.identity()));
        return sorteados.stream()
                .map(porId::get)
                .filter(Objects::nonNull)
                .map(JurisprudenciaService::view)
                .toList();
    }

    /** Valores dos filtros com contagens (so' nao vazios) e o total geral de registros. */
    @Transactional(readOnly = true)
    public Dtos.JurisprudenciaFiltrosView filtros() {
        return new Dtos.JurisprudenciaFiltrosView(
                jurisprudencias.countByMaisCobradaTrue(),
                contagens(jurisprudencias.contarPorTribunal()),
                contagens(jurisprudencias.contarPorTipo()),
                contagens(jurisprudencias.contarPorMateria()),
                contagens(jurisprudencias.contarPorSituacao()),
                jurisprudencias.contarPorAno().stream()
                        .map(l -> new Dtos.FiltroContagemView(String.valueOf(l[0]), ((Number) l[1]).longValue()))
                        .toList());
    }

    private static Dtos.JurisprudenciaView view(Jurisprudencia j) {
        return new Dtos.JurisprudenciaView(
                j.getId(), j.getTribunal(), j.getTipo(), j.getNumeroTema(), j.getMateria(),
                j.getEnunciado(), j.getSituacao(), j.getDataAprovacaoPublicacao(),
                j.getFonteUrl(), j.getObservacoes(), j.getAno());
    }

    private static List<Dtos.FiltroContagemView> contagens(List<Object[]> linhas) {
        return linhas.stream()
                .map(linha -> new Dtos.FiltroContagemView(
                        (String) linha[0], ((Number) linha[1]).longValue()))
                .toList();
    }

    /** Filtro exato: apara e baixa a caixa; em branco vira "" (sem filtro na query). */
    private static String filtro(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.strip().toLowerCase(Locale.ROOT);
    }

    /**
     * Termo de busca em minusculas, com os curingas de LIKE escapados com {@code !}
     * (a query usa {@code ESCAPE '!'}), para "%" ou "_" digitados pelo aluno serem texto.
     */
    private static String busca(String q) {
        String termo = filtro(q);
        return termo.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
