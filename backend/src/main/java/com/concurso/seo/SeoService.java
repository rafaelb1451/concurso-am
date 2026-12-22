package com.concurso.seo;

import com.concurso.domain.MaterialEstudo;
import com.concurso.domain.Plano;
import com.concurso.domain.Question;
import com.concurso.repo.MaterialEstudoRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.QuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Dados das paginas publicas indexaveis.
 *
 * <p>Somente leitura e sem PII: material de estudo (ja publico), contagem de questoes por
 * materia, amostras de questoes <b>sem gabarito</b> e catalogo de planos.</p>
 */
@Service
public class SeoService {

    private final MaterialEstudoRepository materiais;
    private final QuestionRepository questoes;
    private final PlanoRepository planos;

    public SeoService(MaterialEstudoRepository materiais, QuestionRepository questoes,
                      PlanoRepository planos) {
        this.materiais = materiais;
        this.questoes = questoes;
        this.planos = planos;
    }

    @Transactional(readOnly = true)
    public List<MaterialEstudo> materiais() {
        return materiais.findAllByOrderByConcursoAscOrdemAsc();
    }

    @Transactional(readOnly = true)
    public Optional<MaterialEstudo> material(String slug) {
        return materiais.findBySlug(slug);
    }

    @Transactional(readOnly = true)
    public List<Materia> materias() {
        Map<String, Long> porMateria = new LinkedHashMap<>();
        for (QuestionRepository.TopicCount linha : questoes.findTopicCounts(null, null)) {
            porMateria.merge(linha.getMateria(), linha.getTotal(), Long::sum);
        }
        return porMateria.entrySet().stream()
                .map(e -> new Materia(e.getKey(), Slug.de(e.getKey()), e.getValue()))
                .sorted(Comparator.comparingLong(Materia::questoes).reversed()
                        .thenComparing(Materia::nome))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Materia> materia(String slug) {
        String alvo = slug == null ? "" : slug.toLowerCase(Locale.ROOT);
        return materias().stream().filter(m -> m.slug().equals(alvo)).findFirst();
    }

    /**
     * Matérias unificadas em 09/12/2026 (backend/revisoes/unificar-materias.json) cujo nome novo não
     * lembra o antigo: sem isto, o endereço já indexado pelo Google vira 404.
     */
    private static final Map<String, String> UNIFICADAS = Map.ofEntries(
            Map.entry("nocoes-de-administracao-publica", "direito-administrativo"),
            Map.entry("etica-no-servico-publico", "direito-administrativo"),
            Map.entry("saude-publica", "legislacao-do-sus"),
            Map.entry("jurisprudencia-previdenciaria", "direito-previdenciario"),
            Map.entry("auditoria", "controle-interno-e-auditoria"),
            Map.entry("direito-penal-e-processual-penal", "direito-penal"),
            // nomes compostos de lotes antigos que o Google indexou e davam 404 (17/12/2026)
            Map.entry("administracao-conhecimentos-especificos", "administracao-geral"),
            Map.entry("administracao-e-conhecimentos-especificos", "administracao-geral"),
            Map.entry("auditoria-fiscal", "controle-interno-e-auditoria"),
            Map.entry("direito-tributario-regionalidades-norte-ambiental", "direito-tributario"),
            Map.entry("matematica", "raciocinio-logico-matematico"),
            Map.entry("processo-penal", "direito-processual-penal"),
            Map.entry("educacao-processo-legislativo-e-questao-agraria", "legislacao-educacional"),
            Map.entry("educacao-processo-legislativo-questao-agraria", "legislacao-educacional"),
            Map.entry("raciocinio-logico-ti-administracao-publica-e-regionalidade", "raciocinio-logico-matematico"),
            Map.entry("raciocinio-logico-ti-administracao-regionalidades", "raciocinio-logico-matematico"),
            Map.entry("saude-publica-sus-e-epidemiologia", "legislacao-do-sus"),
            Map.entry("saude-publica-sus-epidemiologia", "legislacao-do-sus"),
            Map.entry("saude-publica-sus-vigilancia", "legislacao-do-sus"));

    private static final java.util.Set<String> VAZIAS = java.util.Set.of(
            "de", "da", "do", "das", "dos", "e", "a", "o", "em", "nocoes", "basicas", "basicos", "conhecimentos");

    /**
     * Matéria atual mais parecida com um slug que deixou de existir (nome unificado ou
     * reclassificado: "nocoes-de-direito-constitucional" -> "direito-constitucional"). Vazio se
     * nenhuma tem ao menos metade das palavras em comum — aí o chamador manda para a lista.
     */
    @Transactional(readOnly = true)
    public Optional<Materia> materiaParecida(String slug) {
        String unificada = UNIFICADAS.get(slug == null ? "" : slug.toLowerCase(Locale.ROOT));
        if (unificada != null) {
            Optional<Materia> atual = materia(unificada);
            if (atual.isPresent()) {
                return atual;
            }
        }
        java.util.Set<String> alvo = palavras(slug);
        if (alvo.isEmpty()) {
            return Optional.empty();
        }
        Materia melhor = null;
        double nota = 0;
        for (Materia m : materias()) {
            java.util.Set<String> p = palavras(m.slug());
            long comuns = p.stream().filter(alvo::contains).count();
            java.util.Set<String> uniao = new java.util.HashSet<>(p);
            uniao.addAll(alvo);
            double jaccard = uniao.isEmpty() ? 0 : (double) comuns / uniao.size();
            if (jaccard > nota) {
                nota = jaccard;
                melhor = m;
            }
        }
        return nota >= 0.5 ? Optional.of(melhor) : Optional.empty();
    }

    private static java.util.Set<String> palavras(String slug) {
        java.util.Set<String> s = new java.util.HashSet<>();
        for (String p : (slug == null ? "" : slug.toLowerCase(Locale.ROOT)).split("-")) {
            if (!p.isBlank() && !VAZIAS.contains(p)) {
                s.add(p);
            }
        }
        return s;
    }

    /** Assuntos de uma matéria com a quantidade de questões de cada um, do mais cobrado ao menos. */
    @Transactional(readOnly = true)
    public List<Assunto> assuntos(String materia) {
        Map<String, Long> porAssunto = new LinkedHashMap<>();
        for (QuestionRepository.TopicCount linha : questoes.findTopicCounts(null, null)) {
            if (linha.getMateria().equals(materia) && linha.getAssunto() != null
                    && !linha.getAssunto().isBlank()) {
                porAssunto.merge(linha.getAssunto().strip(), linha.getTotal(), Long::sum);
            }
        }
        return porAssunto.entrySet().stream()
                .map(e -> new Assunto(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(Assunto::questoes).reversed()
                        .thenComparing(Assunto::nome))
                .toList();
    }

    /** Amostra sem gabarito: enunciado e alternativas apenas. */
    @Transactional(readOnly = true)
    public List<Amostra> amostras(String materia, int limite) {
        return questoes.findByMateriaOrderByIdAsc(materia).stream()
                .limit(Math.max(0, limite))
                .map(SeoService::amostra)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Plano> planos() {
        return planos.findByAtivoTrueOrderByValorCentavosAsc();
    }

    private static Amostra amostra(Question q) {
        List<String> alternativas = q.getAlternativas() == null ? List.of() : List.copyOf(q.getAlternativas());
        return new Amostra(q.getEnunciado(), alternativas, q.getBanca(), q.getAno(), q.getAssunto());
    }

    public record Materia(String nome, String slug, long questoes) {
    }

    public record Assunto(String nome, long questoes) {
    }

    public record Amostra(String enunciado, List<String> alternativas, String banca,
                          Integer ano, String assunto) {
    }
}
