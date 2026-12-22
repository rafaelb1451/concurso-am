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
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void desativarQuestaoQueEsteBancoNaoTemNaoERecusa() {
        RevisaoLoader.Resultado r = loader().aplicar(List.of(
                new RevisaoLoader.Revisao("0".repeat(32), null, null, null, false)));
        assertEquals(0, r.recusadas());
        assertEquals(1, r.jaAplicadas());
    }

    @Test
    void revisaoSoDeComentarioPreencheAExplicacaoSemTocarAlternativas() {
        Question q = questions.saveAndFlush(questao());
        List<String> antes = new ArrayList<>(q.getAlternativas());
        RevisaoLoader loader = loader();

        RevisaoLoader.Resultado errado = loader.aplicar(List.of(
                new RevisaoLoader.Revisao(q.getHash(), null, q.getCorreta() + 1, "Comentário da letra errada.")));
        assertEquals(0, errado.aplicadas(), "comentário com gabarito divergente é recusado");
        assertEquals(1, errado.recusadas());

        RevisaoLoader.Resultado ok = loader.aplicar(List.of(
                new RevisaoLoader.Revisao(q.getHash(), null, q.getCorreta(), "Comentário novo da prova.")));
        questions.flush();
        assertEquals(1, ok.aplicadas());
        Question salva = questions.findById(q.getId()).orElseThrow();
        assertEquals("Comentário novo da prova.", salva.getExplicacao());
        assertEquals(antes, new ArrayList<>(salva.getAlternativas()));
        assertEquals(1, loader.aplicar(List.of(
                new RevisaoLoader.Revisao(q.getHash(), null, q.getCorreta(), "Comentário novo da prova."))).jaAplicadas());
    }

    @Test
    void questaoReativadaRecebeTambemOComentario() {
        Question q = questao();
        q.setAtiva(false);
        q = questions.saveAndFlush(q);

        RevisaoLoader.Revisao rev = new RevisaoLoader.Revisao(
                q.getHash(), null, q.getCorreta(), "Comentário da questão que voltou ao ar.", true);
        assertEquals(1, loader().aplicar(List.of(rev)).aplicadas());

        Question salva = questions.findById(q.getId()).orElseThrow();
        assertEquals(true, salva.isAtiva());
        assertEquals("Comentário da questão que voltou ao ar.", salva.getExplicacao());
        assertEquals(1, loader().aplicar(List.of(rev)).jaAplicadas());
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
    void reclassificaMateriaEAssuntoSemMexerNoResto() {
        Question q = questions.saveAndFlush(questao());
        String materiaAntes = q.getMateria();
        RevisaoLoader loader = loader();

        RevisaoLoader.Resultado r = loader.aplicar(List.of(new RevisaoLoader.Revisao(
                q.getHash(), null, null, null, null, "Direito Penal", "Aplicação da lei penal")));

        assertEquals(1, r.aplicadas());
        Question depois = questions.findById(q.getId()).orElseThrow();
        assertEquals("Direito Penal", depois.getMateria());
        assertEquals("Aplicação da lei penal", depois.getAssunto());
        assertEquals(List.of("A", "B", "C"), new ArrayList<>(depois.getAlternativas()));
        assertEquals("Língua Portuguesa", materiaAntes);
        assertEquals(1, loader.aplicar(List.of(new RevisaoLoader.Revisao(
                q.getHash(), null, null, null, null, "Direito Penal", "Aplicação da lei penal"))).jaAplicadas());
    }

    @Test
    void limpaEnunciadoSemMudarOHash() {
        Question q = questions.saveAndFlush(questao());
        String hash = q.getHash();
        String limpo = "Enunciado limpo, sem o cabeçalho do caderno grudado no começo.";
        RevisaoLoader.Resultado r = loader().aplicar(List.of(new RevisaoLoader.Revisao(
                hash, null, null, null, null, null, null, limpo)));
        assertEquals(1, r.aplicadas());
        Question depois = questions.findById(q.getId()).orElseThrow();
        assertEquals(limpo, depois.getEnunciado());
        assertEquals(hash, depois.getHash(), "o hash identifica a questão do seed e as tentativas");
        assertEquals(1, loader().aplicar(List.of(new RevisaoLoader.Revisao(
                hash, null, null, null, null, null, null, limpo))).jaAplicadas());
        // texto curto demais (provável erro) é ignorado
        assertEquals(0, loader().aplicar(List.of(new RevisaoLoader.Revisao(
                hash, null, null, null, null, null, null, "curto"))).aplicadas());
    }

    @Test
    void corrigeOFundamentoSozinhoOuJuntoDasAlternativas() {
        Question q = questao();
        q.setFundamento("Decreto errado");
        q = questions.saveAndFlush(q);
        RevisaoLoader.Revisao so = new RevisaoLoader.Revisao(
                q.getHash(), null, null, null, null, null, null, null, "Decreto certo");

        assertEquals(1, loader().aplicar(List.of(so)).aplicadas());
        Question depois = questions.findById(q.getId()).orElseThrow();
        assertEquals("Decreto certo", depois.getFundamento());
        assertEquals(List.of("A", "B", "C"), new ArrayList<>(depois.getAlternativas()));
        assertEquals(1, loader().aplicar(List.of(so)).jaAplicadas());

        RevisaoLoader.Revisao junto = new RevisaoLoader.Revisao(q.getHash(), List.of("x", "y", "z"), 2,
                "Comentário.", null, null, null, null, "Lei certa");
        assertEquals(1, loader().aplicar(List.of(junto)).aplicadas());
        depois = questions.findById(q.getId()).orElseThrow();
        assertEquals("Lei certa", depois.getFundamento());
        assertEquals(List.of("x", "y", "z"), new ArrayList<>(depois.getAlternativas()));
        assertEquals(1, loader().aplicar(List.of(junto)).jaAplicadas());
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
                // item de certo ou errado (ANPD) tem duas; as demais autorais, cinco
                assertTrue(rev.alternativas().size() == 5 || rev.alternativas().equals(List.of("Certo", "Errado")),
                        "revisão com alternativas fora do padrão: " + rev.hash());
            } else if (rev.explicacao() != null) {
                // comentário de prova oficial: precisa do gabarito (o loader confere com o banco)
                assertTrue(rev.correta() != null && rev.explicacao().startsWith("Gabarito: "),
                        "comentário sem gabarito ou fora do padrão: " + rev.hash());
            } else if (rev.materia() == null && rev.assunto() == null && rev.enunciado() == null
                    && rev.fundamento() == null) {
                assertEquals(Boolean.FALSE, rev.ativa(),
                        "sem alternativas nem comentário, a revisão só pode desativar, reclassificar, limpar o enunciado ou corrigir o fundamento");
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
    void arquivoRealAplicaSobreOsSeedsSemMudarGabarito() throws Exception {
        // importa os dois seeds de verdade, na ordem do boot, e aplica as revisões publicadas
        for (String arquivo : List.of("classpath:seed-completo.json", "classpath:seed-extra.json")) {
            QuestionPayload[] seed;
            try (var in = new DefaultResourceLoader().getResource(arquivo).getInputStream()) {
                seed = new ObjectMapper().readValue(in, QuestionPayload[].class);
            }
            var report = new com.concurso.service.ImportService(questions).importar(List.of(seed));
            // duplicata é o caso normal; qualquer outro erro é questão que nunca chega ao banco
            // (foi assim que 2.033 questões de prova ficaram de fora por falta de assunto)
            List<String> recusadas = report.erros().stream().filter(e -> !e.contains("ja existe")).toList();
            assertEquals(List.of(), recusadas.stream().limit(5).toList(),
                    arquivo + ": " + recusadas.size() + " questões recusadas na importação");
        }
        java.util.Map<Long, Integer> gabaritoAntes = new java.util.HashMap<>();
        questions.findAll().forEach(q -> gabaritoAntes.put(q.getId(), q.getCorreta()));

        RevisaoLoader.Revisao[] itens;
        try (var in = new DefaultResourceLoader().getResource("classpath:seed-revisoes.json").getInputStream()) {
            itens = new ObjectMapper().readValue(in, RevisaoLoader.Revisao[].class);
        }
        RevisaoLoader.Resultado r = loader().aplicar(List.of(itens));
        questions.flush();

        // toda revisão (alternativas e desativações) precisa casar com uma questão do banco
        // (reclassificações já vêm gravadas no seed-extra, então contam como "já aplicadas")
        assertEquals(0, r.recusadas(), "toda revisão deve casar com o banco");
        assertEquals(itens.length, r.aplicadas() + r.jaAplicadas());
        questions.findAll().forEach(q ->
                assertEquals(gabaritoAntes.get(q.getId()), q.getCorreta(), "revisão não pode mudar gabarito"));
        assertEquals(0, loader().aplicar(List.of(itens)).aplicadas(), "reaplicar não muda nada");

        // nomes de matéria unificados: os antigos somem do que o aluno vê, e nada fica misturado
        java.util.Set<String> materias = new java.util.TreeSet<>();
        questions.findByAtivaTrue().forEach(q -> materias.add(q.getMateria()));
        try (var in = java.nio.file.Files.newInputStream(
                java.nio.file.Path.of("..", "backend", "revisoes", "unificar-materias.json"))) {
            for (var regra : new ObjectMapper().readTree(in)) {
                assertTrue(!materias.contains(regra.get("de").asText()), regra.get("de").asText());
            }
        }
        assertTrue(materias.stream().noneMatch(m -> m.contains(" / ")), materias::toString);

        // etiquetas de certame: todas casam com o banco e cada certame vendido passa de 1.000
        CertameLoader.Etiqueta[] etiquetas;
        try (var in = new DefaultResourceLoader().getResource("classpath:seed-certames.json").getInputStream()) {
            etiquetas = new ObjectMapper().readValue(in, CertameLoader.Etiqueta[].class);
        }
        CertameLoader certames = new CertameLoader(questions, new ObjectMapper(), new DefaultResourceLoader(),
                transactionManager);
        CertameLoader.Resultado rc = certames.aplicar(List.of(etiquetas));
        questions.flush();
        assertEquals(0, rc.naoEncontradas(), "etiqueta para questão que não existe");
        for (String cert : List.of("PM-AM", "PC-AM", "CREA-AM")) {
            long n = questions.findAll().stream()
                    .filter(q -> q.isAtiva() && q.getConcursos().contains(cert)).count();
            assertTrue(n >= 1000, cert + " tem só " + n + " questões ativas");
        }
        // todo certame que tem material publicado precisa ter banco de questões de verdade
        // (antes de 01/12/2026, dez certames com material tinham zero questões)
        java.util.Set<String> comMaterial = new java.util.TreeSet<>();
        try (var in = new DefaultResourceLoader().getResource("classpath:materiais.json").getInputStream()) {
            for (var m : new ObjectMapper().readTree(in)) {
                comMaterial.add(m.get("concurso").asText());
            }
        }
        for (String cert : comMaterial) {
            long n = questions.findAll().stream()
                    .filter(q -> q.isAtiva() && q.getConcursos().contains(cert)).count();
            assertTrue(n >= 800, cert + " tem material mas só " + n + " questões ativas");
        }
        assertEquals(0, certames.aplicar(List.of(etiquetas)).alteradas(), "reaplicar não muda nada");
    }

    @Test
    void etiquetaDeCertameSoAcrescenta() {
        Question q = questao();
        q.setConcursos(new java.util.LinkedHashSet<>(List.of("PC-RJ")));
        q = questions.saveAndFlush(q);
        CertameLoader loader = new CertameLoader(questions, new ObjectMapper(), new DefaultResourceLoader(),
                transactionManager);
        CertameLoader.Resultado r = loader.aplicar(List.of(
                new CertameLoader.Etiqueta(q.getHash(), List.of("pc-am", "inválido!")),
                new CertameLoader.Etiqueta("0".repeat(32), List.of("PM-AM"))));
        questions.flush();
        assertEquals(1, r.alteradas());
        assertEquals(1, r.naoEncontradas());
        assertEquals(Set.of("PC-RJ", "PC-AM"), questions.findById(q.getId()).orElseThrow().getConcursos());
    }

    @Test
    void etiquetaReclassificadaRemoveSoODerivadoENuncaZeraOsCertames() {
        Question q = questao();
        q.setConcursos(new java.util.LinkedHashSet<>(List.of("PC-RJ", "PC-AM", "PF")));
        q = questions.saveAndFlush(q);
        CertameLoader loader = new CertameLoader(questions, new ObjectMapper(), new DefaultResourceLoader(),
                transactionManager);
        loader.aplicar(List.of(new CertameLoader.Etiqueta(q.getHash(), List.of("PRF"), List.of("PC-AM", "PF"))));
        questions.flush();
        assertEquals(Set.of("PC-RJ", "PRF"), questions.findById(q.getId()).orElseThrow().getConcursos());

        Question so = questao();
        so.setEnunciado("Outra questão de teste, com um único certame, que não pode ficar sem nenhum.");
        so.setHash(QuestionPayload.hashDe(so.getEnunciado()));
        so.setConcursos(new java.util.LinkedHashSet<>(List.of("PC-AM")));
        so = questions.saveAndFlush(so);
        loader.aplicar(List.of(new CertameLoader.Etiqueta(so.getHash(), List.of(), List.of("PC-AM"))));
        questions.flush();
        assertEquals(Set.of("PC-AM"), questions.findById(so.getId()).orElseThrow().getConcursos());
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
