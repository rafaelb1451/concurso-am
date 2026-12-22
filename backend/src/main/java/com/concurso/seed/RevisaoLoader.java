package com.concurso.seed;

import com.concurso.domain.Question;
import com.concurso.repo.QuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Revisões de questões já existentes ({@code classpath:seed-revisoes.json}).
 *
 * <p>Os seeds só <b>inserem</b> (deduplicam por hash do enunciado), então reescrever uma questão
 * no JSON não chegava a um banco já populado. Este carregador roda em todo boot, depois dos seeds,
 * localiza a questão pelo hash e troca o texto das alternativas (e, opcionalmente, o comentário).</p>
 *
 * <p>Regra de segurança: a revisão <b>nunca muda o gabarito nem a quantidade de alternativas</b>.
 * As tentativas ({@code attempts}) guardam o índice escolhido; trocar a ordem reescreveria o
 * histórico do aluno. Revisão com gabarito diferente do banco é recusada e vai para o log.
 * Idempotente: se o texto já é o revisado, nada é gravado.</p>
 */
@Component
@Order(4)
public class RevisaoLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RevisaoLoader.class);

    /**
     * Item do arquivo de revisões. {@code explicacao} é opcional. {@code ativa = false} tira a
     * questão de circulação (sem apagar); nesse caso {@code alternativas} pode vir nulo.
     */
    public record Revisao(String hash, List<String> alternativas, Integer correta, String explicacao,
                          Boolean ativa, String materia, String assunto, String enunciado, String fundamento) {
        public Revisao(String hash, List<String> alternativas, Integer correta, String explicacao,
                       Boolean ativa, String materia, String assunto, String enunciado) {
            this(hash, alternativas, correta, explicacao, ativa, materia, assunto, enunciado, null);
        }

        public Revisao(String hash, List<String> alternativas, Integer correta, String explicacao) {
            this(hash, alternativas, correta, explicacao, null, null, null, null);
        }

        public Revisao(String hash, List<String> alternativas, Integer correta, String explicacao,
                       Boolean ativa) {
            this(hash, alternativas, correta, explicacao, ativa, null, null, null);
        }

        public Revisao(String hash, List<String> alternativas, Integer correta, String explicacao,
                       Boolean ativa, String materia, String assunto) {
            this(hash, alternativas, correta, explicacao, ativa, materia, assunto, null);
        }

        /**
         * Só corrige metadados ou texto (matéria/assunto errados, lixo de cabeçalho do caderno no
         * enunciado, fundamento citando a norma errada), sem mexer em alternativas, gabarito, comentário ou circulação.
         */
        boolean soClassificacao() {
            return alternativas == null && ativa == null && (explicacao == null || explicacao.isBlank())
                    && (materia != null || assunto != null || enunciado != null || fundamento != null);
        }
    }

    /**
     * Corrige o texto do enunciado (lixo de cabeçalho/rodapé do caderno grudado na extração). O
     * hash da questão NÃO muda: ele identifica a questão do seed e as tentativas já gravadas.
     */
    private static boolean corrigirEnunciado(Revisao rev, Question q) {
        String novo = rev.enunciado();
        if (novo == null || novo.isBlank() || novo.length() < 20 || novo.length() > 20_000
                || novo.equals(q.getEnunciado())) {
            return false;
        }
        q.setEnunciado(novo);
        return true;
    }

    /** Corrige o fundamento (artigo ou norma citada errada). A coluna é TEXT; o teto só barra erro grosseiro. */
    private static boolean corrigirFundamento(Revisao rev, Question q) {
        String novo = rev.fundamento();
        if (novo == null || novo.isBlank() || novo.length() > 2_000 || novo.equals(q.getFundamento())) {
            return false;
        }
        q.setFundamento(novo);
        return true;
    }

    /** Corrige matéria/assunto (até 60/120 caracteres, limites das colunas); devolve se mudou. */
    private static boolean reclassificar(Revisao rev, Question q) {
        boolean mudou = false;
        if (rev.materia() != null && !rev.materia().isBlank() && rev.materia().length() <= 60
                && !rev.materia().equals(q.getMateria())) {
            q.setMateria(rev.materia());
            mudou = true;
        }
        if (rev.assunto() != null && !rev.assunto().isBlank() && rev.assunto().length() <= 120
                && !rev.assunto().equals(q.getAssunto())) {
            q.setAssunto(rev.assunto());
            mudou = true;
        }
        return mudou;
    }

    public record Resultado(int recebidas, int aplicadas, int jaAplicadas, int recusadas) {
    }

    private final QuestionRepository questions;
    private final ObjectMapper mapper;
    private final ResourceLoader resourceLoader;
    private final TransactionTemplate tx;

    @Value("${concurso.seed.revisoes-arquivo:classpath:seed-revisoes.json}")
    private String arquivo;

    public RevisaoLoader(QuestionRepository questions, ObjectMapper mapper, ResourceLoader resourceLoader,
                         PlatformTransactionManager transactionManager) {
        this.tx = new TransactionTemplate(transactionManager);
        this.questions = questions;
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
            log.info("Revisões de questões ausentes ({}); nada a aplicar.", arquivo);
            return;
        }
        Revisao[] itens;
        try (InputStream in = recurso.getInputStream()) {
            itens = mapper.readValue(in, Revisao[].class);
        }
        List<Revisao> lista = itens == null ? List.of() : List.of(itens);
        // uma transacao: as alternativas sao colecao LAZY e precisam da sessao aberta
        Resultado r = tx.execute(status -> aplicar(lista));
        log.info("Revisões de questões: {} recebidas, {} aplicadas, {} já aplicadas, {} recusadas.",
                r.recebidas(), r.aplicadas(), r.jaAplicadas(), r.recusadas());
    }

    /** Aplica as revisoes; precisa ser chamado dentro de uma transacao. */
    public Resultado aplicar(List<Revisao> itens) {
        if (itens.isEmpty()) {
            return new Resultado(0, 0, 0, 0);
        }
        Map<String, Question> porHash = new HashMap<>();
        for (Question q : questions.findAll()) {
            if (q.getHash() != null) {
                porHash.put(q.getHash(), q);
            }
        }
        int aplicadas = 0;
        int jaAplicadas = 0;
        int recusadas = 0;
        List<Question> paraSalvar = new ArrayList<>();
        for (Revisao rev : itens) {
            Question q = rev == null || rev.hash() == null ? null : porHash.get(rev.hash());
            if (q == null && rev != null && rev.hash() != null && Boolean.FALSE.equals(rev.ativa())) {
                // tirar do ar uma questão que este banco nem tem: já está como deveria
                jaAplicadas++;
                continue;
            }
            if (q == null) {
                // questão ainda não importada neste banco (ou hash errado): nada a fazer
                recusadas++;
                continue;
            }
            boolean reclassificou = reclassificar(rev, q) | corrigirEnunciado(rev, q) | corrigirFundamento(rev, q);
            if (rev.soClassificacao()) {
                if (reclassificou) {
                    paraSalvar.add(q);
                    aplicadas++;
                } else {
                    jaAplicadas++;
                }
                continue;
            }
            if (reclassificou) {
                paraSalvar.add(q);
            }
            // decisao do admin no painel vale mais que a circulacao definida pela revisao
            boolean mudaAtiva = !q.isCirculacaoManual() && rev.ativa() != null && rev.ativa() != q.isAtiva();
            if (rev.alternativas() == null && rev.ativa() != null
                    && (rev.explicacao() == null || rev.explicacao().isBlank())) {
                // revisão só de circulação (ex.: tirar questão defeituosa do ar); com comentário
                // junto (questão reativada), quem trata é o bloco seguinte
                if (mudaAtiva) {
                    q.setAtiva(rev.ativa());
                    paraSalvar.add(q);
                    aplicadas++;
                } else {
                    jaAplicadas++;
                }
                continue;
            }
            if (rev.alternativas() == null && rev.explicacao() != null && !rev.explicacao().isBlank()) {
                // revisão só de comentário: o gabarito informado (se houver) precisa bater com o
                // do banco, senão o comentário explicaria a alternativa errada
                if (rev.correta() != null && !rev.correta().equals(q.getCorreta())) {
                    log.warn("Comentário recusado para a questão {} ({}): gabarito diferente do banco",
                            q.getId(), rev.hash());
                    recusadas++;
                    continue;
                }
                boolean mudaExplicacao = !rev.explicacao().equals(q.getExplicacao());
                if (!mudaExplicacao && !mudaAtiva) {
                    jaAplicadas++;
                    continue;
                }
                if (mudaExplicacao) {
                    q.setExplicacao(rev.explicacao());
                }
                if (mudaAtiva) {
                    q.setAtiva(rev.ativa());
                }
                paraSalvar.add(q);
                aplicadas++;
                continue;
            }
            String problema = problema(rev, q);
            if (problema != null) {
                log.warn("Revisão recusada para a questão {} ({}): {}", q.getId(), rev.hash(), problema);
                recusadas++;
                continue;
            }
            boolean mesmasAlternativas = q.getAlternativas().equals(rev.alternativas());
            boolean mesmaExplicacao = rev.explicacao() == null || rev.explicacao().isBlank()
                    || rev.explicacao().equals(q.getExplicacao());
            if (mesmasAlternativas && mesmaExplicacao && !mudaAtiva) {
                jaAplicadas++;
                continue;
            }
            if (mudaAtiva) {
                q.setAtiva(rev.ativa());
            }
            if (!mesmasAlternativas) {
                // altera a coleção gerenciada (OrderColumn) em vez de trocar a referência
                for (int i = 0; i < rev.alternativas().size(); i++) {
                    q.getAlternativas().set(i, rev.alternativas().get(i));
                }
            }
            if (!mesmaExplicacao) {
                q.setExplicacao(rev.explicacao());
            }
            paraSalvar.add(q);
            aplicadas++;
        }
        questions.saveAll(paraSalvar);
        return new Resultado(itens.size(), aplicadas, jaAplicadas, recusadas);
    }

    private static String problema(Revisao rev, Question q) {
        if (rev.alternativas() == null || rev.alternativas().stream().anyMatch(a -> a == null || a.isBlank())) {
            return "alternativa vazia";
        }
        if (rev.alternativas().size() != q.getAlternativas().size()) {
            return "quantidade de alternativas diferente do banco";
        }
        if (rev.correta() == null || !rev.correta().equals(q.getCorreta())) {
            return "gabarito diferente do banco (revisão não pode mudar a ordem)";
        }
        if (rev.alternativas().stream().anyMatch(a -> a.length() > 1000)) {
            return "alternativa maior que 1000 caracteres";
        }
        return null;
    }
}
