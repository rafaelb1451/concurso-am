package com.concurso.seed;

import com.concurso.domain.Concursos;
import com.concurso.domain.DiscursivaCriterio;
import com.concurso.domain.DiscursivaTema;
import com.concurso.repo.DiscursivaCriterioRepository;
import com.concurso.repo.DiscursivaNotaRepository;
import com.concurso.repo.DiscursivaTemaRepository;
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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Carrega os temas do treino de discursiva de {@code classpath:seed-discursiva.json}.
 *
 * <p>Idempotente pelo {@code codigo} do tema: o que já existe é atualizado, o que é novo é criado
 * e reiniciar não duplica. Os critérios são casados pela posição (ordem 1, 2, 3...): mudar o texto
 * ou o peso de um critério preserva o id e, portanto, as autoavaliações já feitas; critério que
 * sai do arquivo é apagado com as suas notas. Tema removido do arquivo não é apagado (as
 * respostas dos alunos apontam para ele): use {@code "ativo": false}.</p>
 *
 * <p>Tema inválido (campo faltando, tipo desconhecido, pesos que não somam a pontuação) é ignorado
 * com um {@code WARN}, sem derrubar o boot.</p>
 */
@Component
@Order(8)
public class DiscursivaSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DiscursivaSeeder.class);

    private final DiscursivaTemaRepository temas;
    private final DiscursivaCriterioRepository criterios;
    private final DiscursivaNotaRepository notas;
    private final ObjectMapper mapper;
    private final ResourceLoader resourceLoader;

    @Value("${concurso.discursiva.arquivo:classpath:seed-discursiva.json}")
    private String arquivo;

    public DiscursivaSeeder(DiscursivaTemaRepository temas, DiscursivaCriterioRepository criterios,
                            DiscursivaNotaRepository notas, ObjectMapper mapper,
                            ResourceLoader resourceLoader) {
        this.temas = temas;
        this.criterios = criterios;
        this.notas = notas;
        this.mapper = mapper;
        this.resourceLoader = resourceLoader;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (arquivo == null || arquivo.isBlank()) {
            log.info("Seed de discursiva desativado (concurso.discursiva.arquivo vazio).");
            return;
        }
        Resource recurso = resourceLoader.getResource(arquivo);
        if (!recurso.exists()) {
            log.info("Seed de discursiva ausente ({}); nada a carregar.", arquivo);
            return;
        }
        DiscursivaPayload[] itens;
        try (InputStream in = recurso.getInputStream()) {
            itens = mapper.readValue(in, DiscursivaPayload[].class);
        }
        int criados = 0;
        int atualizados = 0;
        int ignorados = 0;
        Set<String> vistos = new LinkedHashSet<>();
        for (int i = 0; i < itens.length; i++) {
            DiscursivaPayload p = itens[i];
            String erro = validar(p);
            if (erro == null && !vistos.add(p.codigo().strip())) {
                erro = "codigo duplicado no arquivo";
            }
            if (erro != null) {
                log.warn("Tema de discursiva #{} ignorado: {}.", i + 1, erro);
                ignorados++;
                continue;
            }
            DiscursivaTema tema = temas.findByCodigo(p.codigo().strip()).orElse(null);
            boolean novo = tema == null;
            if (novo) {
                tema = new DiscursivaTema();
                tema.setCodigo(p.codigo().strip());
            }
            copiar(p, tema, i);
            temas.save(tema);
            sincronizarCriterios(tema.getId(), p.criterios());
            if (novo) {
                criados++;
            } else {
                atualizados++;
            }
        }
        log.info("Temas de discursiva: {} criados, {} atualizados, {} ignorados.", criados, atualizados,
                ignorados);
    }

    static String validar(DiscursivaPayload p) {
        if (p == null) {
            return "item nulo";
        }
        if (vazio(p.codigo()) || p.codigo().strip().length() > 60) {
            return "codigo ausente ou maior que 60";
        }
        if (vazio(p.certame()) || !Concursos.valido(Concursos.normalizar(p.certame()))) {
            return "certame invalido";
        }
        if (!DiscursivaTema.REDACAO.equals(p.tipo()) && !DiscursivaTema.SITUACAO_PROBLEMA.equals(p.tipo())
                && !DiscursivaTema.QUESTAO.equals(p.tipo())) {
            return "tipo deve ser REDACAO, SITUACAO_PROBLEMA ou QUESTAO";
        }
        if (vazio(p.materia()) || p.materia().length() > 120 || vazio(p.assunto()) || p.assunto().length() > 160
                || vazio(p.titulo()) || p.titulo().length() > 200) {
            return "materia/assunto/titulo ausente ou longo demais";
        }
        if (p.formacao() != null && p.formacao().length() > 30) {
            return "formacao longa demais";
        }
        if (vazio(p.enunciado()) || vazio(p.respostaModelo())) {
            return "enunciado e respostaModelo sao obrigatorios";
        }
        if (p.limiteLinhas() == null || p.limiteLinhas() < 1 || p.pontuacaoMaxima() == null
                || p.pontuacaoMaxima() < 1) {
            return "limiteLinhas e pontuacaoMaxima devem ser positivos";
        }
        if (p.linhasMinimas() != null && (p.linhasMinimas() < 1 || p.linhasMinimas() > p.limiteLinhas())) {
            return "linhasMinimas deve ficar entre 1 e limiteLinhas";
        }
        if (p.criterios() == null || p.criterios().isEmpty()) {
            return "sem criterios";
        }
        int soma = 0;
        for (DiscursivaPayload.Criterio c : p.criterios()) {
            if (c == null || vazio(c.nome()) || c.nome().length() > 120 || vazio(c.descricao())
                    || c.pontosMax() == null || c.pontosMax() < 1) {
                return "criterio invalido";
            }
            soma += c.pontosMax();
        }
        if (soma != p.pontuacaoMaxima()) {
            return "pesos dos criterios somam " + soma + " e a pontuacaoMaxima e " + p.pontuacaoMaxima();
        }
        return null;
    }

    private static void copiar(DiscursivaPayload p, DiscursivaTema t, int posicao) {
        t.setCertame(Concursos.normalizar(p.certame()));
        t.setTipo(p.tipo());
        t.setFormacao(vazio(p.formacao()) ? null : p.formacao().strip());
        t.setMateria(p.materia().strip());
        t.setAssunto(p.assunto().strip());
        t.setTitulo(p.titulo().strip());
        t.setEnunciado(p.enunciado().strip());
        t.setLimiteLinhas(p.limiteLinhas());
        t.setLinhasMinimas(p.linhasMinimas());
        t.setPontuacaoMaxima(p.pontuacaoMaxima());
        t.setRespostaModelo(p.respostaModelo().strip());
        t.setErrosComuns(p.errosComuns() == null ? null : String.join("\n", p.errosComuns()));
        t.setFundamento(vazio(p.fundamento()) ? null : p.fundamento().strip());
        t.setOrdem(p.ordem() == null ? posicao : p.ordem());
        t.setAtivo(p.ativo() == null || p.ativo());
        t.setAtualizadoEm(Instant.now());
    }

    private void sincronizarCriterios(Long temaId, List<DiscursivaPayload.Criterio> novos) {
        Map<Integer, DiscursivaCriterio> existentes = new HashMap<>();
        for (DiscursivaCriterio c : criterios.findByTemaIdOrderByOrdemAsc(temaId)) {
            existentes.put(c.getOrdem(), c);
        }
        for (int i = 0; i < novos.size(); i++) {
            DiscursivaPayload.Criterio n = novos.get(i);
            DiscursivaCriterio c = existentes.remove(i + 1);
            if (c == null) {
                c = new DiscursivaCriterio();
                c.setTemaId(temaId);
                c.setOrdem(i + 1);
            }
            c.setNome(n.nome().strip());
            c.setDescricao(n.descricao().strip());
            c.setPontosMax(n.pontosMax());
            criterios.save(c);
        }
        for (DiscursivaCriterio sobra : existentes.values()) {
            notas.deleteByCriterioId(sobra.getId());
            criterios.delete(sobra);
        }
    }

    private static boolean vazio(String s) {
        return s == null || s.isBlank();
    }
}
