package com.concurso.seed;

import com.concurso.domain.Origem;
import com.concurso.domain.Question;
import com.concurso.repo.QuestionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Revisões chegam a um banco já populado, sem duplicar, sem mudar gabarito e sem reaplicar.
 */
@DataJpaTest
class RevisaoLoaderTest {

    @Autowired
    private QuestionRepository questions;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void aplicaUmaVezENaoReaplica() {
        Question q = questions.saveAndFlush(questao());
        RevisaoLoader loader = loader();
        List<String> novas = List.of("alternativa A revisada", "alternativa B revisada", "curta");
        RevisaoLoader.Revisao rev = new RevisaoLoader.Revisao(q.getHash(), novas, 2, "Comentário novo.");

        RevisaoLoader.Resultado primeira = loader.aplicar(List.of(rev));
        questions.flush();

        assertEquals(1, primeira.aplicadas());
        Question salva = questions.findById(q.getId()).orElseThrow();
        assertEquals(novas, new ArrayList<>(salva.getAlternativas()));
        assertEquals(2, salva.getCorreta());
        assertEquals("Comentário novo.", salva.getExplicacao());
        assertEquals(1, questions.count(), "revisão não pode inserir questão nova");

        RevisaoLoader.Resultado segunda = loader.aplicar(List.of(rev));
        assertEquals(0, segunda.aplicadas());
        assertEquals(1, segunda.jaAplicadas());
    }

    @Test
    void recusaRevisaoQueMudaOGabaritoOuAQuantidade() {
        Question q = questions.saveAndFlush(questao());
        RevisaoLoader loader = loader();

        RevisaoLoader.Resultado r = loader.aplicar(List.of(
                new RevisaoLoader.Revisao(q.getHash(), List.of("x", "y", "z"), 0, null),
                new RevisaoLoader.Revisao(q.getHash(), List.of("x", "y"), 2, null),
                new RevisaoLoader.Revisao("hash-que-nao-existe", List.of("x", "y", "z"), 2, null)));

        assertEquals(0, r.aplicadas());
        assertEquals(3, r.recusadas());
        assertEquals(List.of("A", "B", "C"),
                new ArrayList<>(questions.findById(q.getId()).orElseThrow().getAlternativas()));
    }

    @Test
    void arquivoReal_temGabaritoEQuantidadeValidos() throws Exception {
        // o arquivo publicado precisa ser lido sem erro (formato do record)
        RevisaoLoader.Revisao[] itens;
        try (var in = new DefaultResourceLoader().getResource("classpath:seed-revisoes.json").getInputStream()) {
            itens = new ObjectMapper().readValue(in, RevisaoLoader.Revisao[].class);
        }
        for (RevisaoLoader.Revisao rev : itens) {
            assertEquals(32, rev.hash().length(), "hash com 32 hex");
            if (rev.alternativas() != null) {
                assertEquals(5, rev.alternativas().size(), "revisões do banco principal têm 5 alternativas");
            } else {
                assertEquals(Boolean.FALSE, rev.ativa(), "sem alternativas, a revisão só pode desativar");
            }
        }
    }

    @Test
    void desativarTiraDasListagensSemApagar() {
        Question q = questions.saveAndFlush(questao());
        RevisaoLoader loader = loader();

        RevisaoLoader.Resultado r = loader.aplicar(List.of(
                new RevisaoLoader.Revisao(q.getHash(), null, null, null, false)));
        questions.flush();

        assertEquals(1, r.aplicadas());
        assertEquals(1, questions.count(), "a questão continua no banco (histórico)");
        assertEquals(0, questions.findByMateriaOrderByIdAsc("Língua Portuguesa").size());
        assertEquals(0, questions.countByAtivaTrue());
        assertEquals(1, loader.aplicar(List.of(
                new RevisaoLoader.Revisao(q.getHash(), null, null, null, false))).jaAplicadas());
    }

    @Test
    void arquivoRealAplicaSobreOSeedCompletoSemMudarGabarito() throws Exception {
        // importa o banco principal de verdade e aplica as revisões publicadas
        QuestionPayload[] seed;
        try (var in = new DefaultResourceLoader().getResource("classpath:seed-completo.json").getInputStream()) {
            seed = new ObjectMapper().readValue(in, QuestionPayload[].class);
        }
        new com.concurso.service.ImportService(questions).importar(List.of(seed));
        java.util.Map<Long, Integer> gabaritoAntes = new java.util.HashMap<>();
        questions.findAll().forEach(q -> gabaritoAntes.put(q.getId(), q.getCorreta()));

        RevisaoLoader.Revisao[] itens;
        try (var in = new DefaultResourceLoader().getResource("classpath:seed-revisoes.json").getInputStream()) {
            itens = new ObjectMapper().readValue(in, RevisaoLoader.Revisao[].class);
        }
        RevisaoLoader.Resultado r = loader().aplicar(List.of(itens));
        questions.flush();

        long revisoesDeAlternativas = java.util.Arrays.stream(itens).filter(i -> i.alternativas() != null).count();
        // as revisões de alternativas são todas do seed-completo; as desativações são do seed-extra,
        // que não foi importado aqui (por isso entram como "recusadas": hash ausente neste banco)
        assertEquals(revisoesDeAlternativas, r.aplicadas(), "toda revisão de alternativas deve casar com o banco");
        questions.findAll().forEach(q ->
                assertEquals(gabaritoAntes.get(q.getId()), q.getCorreta(), "revisão não pode mudar gabarito"));
        assertEquals(0, loader().aplicar(List.of(itens)).aplicadas(), "reaplicar não muda nada");
    }

    private RevisaoLoader loader() {
        return new RevisaoLoader(questions, new ObjectMapper(), new DefaultResourceLoader(), transactionManager);
    }

    private static Question questao() {
        Question q = new Question();
        q.setMateria("Língua Portuguesa");
        q.setAssunto("Crase");
        q.setOrigem(Origem.AUTORAL);
        q.setBanca("FGV");
        q.setEnunciado("Questão de teste usada para verificar a revisão de alternativas.");
        q.setAlternativas(new ArrayList<>(List.of("A", "B", "C")));
        q.setCorreta(2);
        q.setConcursos(Set.of("PM-AM"));
        q.setHash(QuestionPayload.hashDe(q.getEnunciado()));
        return q;
    }
}
