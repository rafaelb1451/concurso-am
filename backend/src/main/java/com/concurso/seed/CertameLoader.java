package com.concurso.seed;

import com.concurso.domain.Concursos;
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
 * Acrescenta etiquetas de certame a questões que já estão no banco.
 *
 * <p>Os seeds só inserem; uma questão de prova da PC-RJ, por exemplo, nasce marcada só com
 * {@code PC-RJ}. Quando o assunto também cai no edital da PC-AM, o arquivo
 * {@code seed-certames.json} (gerado por {@code tools/mapear-certames.mjs}) pede para somar a
 * etiqueta. O loader acrescenta e é idempotente: roda em todo boot. A única remoção é a do campo
 * {@code remover}, que o script só preenche para questões reclassificadas (matéria corrigida),
 * cujas etiquetas derivadas da matéria errada deixaram de valer.</p>
 */
@Component
@Order(5)
public class CertameLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CertameLoader.class);

    public record Etiqueta(String hash, List<String> concursos, List<String> remover) {
        public Etiqueta(String hash, List<String> concursos) {
            this(hash, concursos, null);
        }
    }

    public record Resultado(int recebidas, int alteradas, int semMudanca, int naoEncontradas) {
    }

    private final QuestionRepository questions;
    private final ObjectMapper mapper;
    private final ResourceLoader resourceLoader;
    private final TransactionTemplate tx;

    @Value("${concurso.seed.certames-arquivo:classpath:seed-certames.json}")
    private String arquivo;

    public CertameLoader(QuestionRepository questions, ObjectMapper mapper, ResourceLoader resourceLoader,
                         PlatformTransactionManager transactionManager) {
        this.questions = questions;
        this.mapper = mapper;
        this.resourceLoader = resourceLoader;
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (arquivo == null || arquivo.isBlank()) {
            return;
        }
        Resource recurso = resourceLoader.getResource(arquivo);
        if (!recurso.exists()) {
            return;
        }
        Etiqueta[] itens;
        try (InputStream in = recurso.getInputStream()) {
            itens = mapper.readValue(in, Etiqueta[].class);
        }
        List<Etiqueta> lista = itens == null ? List.of() : List.of(itens);
        Resultado r = tx.execute(status -> aplicar(lista));
        log.info("Etiquetas de certame: {} recebidas, {} questões alteradas, {} sem mudança, {} não encontradas.",
                r.recebidas(), r.alteradas(), r.semMudanca(), r.naoEncontradas());
    }

    public Resultado aplicar(List<Etiqueta> itens) {
        if (itens.isEmpty()) {
            return new Resultado(0, 0, 0, 0);
        }
        Map<String, Question> porHash = new HashMap<>();
        for (Question q : questions.findAll()) {
            if (q.getHash() != null) {
                porHash.put(q.getHash(), q);
            }
        }
        int alteradas = 0;
        int semMudanca = 0;
        int naoEncontradas = 0;
        List<Question> paraSalvar = new ArrayList<>();
        for (Etiqueta e : itens) {
            Question q = e == null || e.hash() == null ? null : porHash.get(e.hash());
            if (q == null || (e.concursos() == null && e.remover() == null)) {
                naoEncontradas++;
                continue;
            }
            boolean mudou = false;
            for (String bruto : e.concursos() == null ? List.<String>of() : e.concursos()) {
                String c = Concursos.normalizar(bruto);
                if (c != null && Concursos.valido(c) && q.getConcursos().add(c)) {
                    mudou = true;
                }
            }
            if (e.remover() != null && q.getConcursos().size() > 1) {
                for (String bruto : e.remover()) {
                    String c = Concursos.normalizar(bruto);
                    // nunca deixa a questão sem certame nenhum
                    if (c != null && q.getConcursos().size() > 1 && q.getConcursos().remove(c)) {
                        mudou = true;
                    }
                }
            }
            if (mudou) {
                paraSalvar.add(q);
                alteradas++;
            } else {
                semMudanca++;
            }
        }
        questions.saveAll(paraSalvar);
        return new Resultado(itens.size(), alteradas, semMudanca, naoEncontradas);
    }
}
