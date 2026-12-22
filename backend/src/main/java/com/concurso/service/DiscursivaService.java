package com.concurso.service;

import com.concurso.domain.DiscursivaCriterio;
import com.concurso.domain.DiscursivaNota;
import com.concurso.domain.DiscursivaResposta;
import com.concurso.domain.DiscursivaTema;
import com.concurso.domain.Plano;
import com.concurso.repo.DiscursivaCriterioRepository;
import com.concurso.repo.DiscursivaNotaRepository;
import com.concurso.repo.DiscursivaRespostaRepository;
import com.concurso.repo.DiscursivaTemaRepository;
import com.concurso.web.DtosDiscursiva.AcessoView;
import com.concurso.web.DtosDiscursiva.CertameView;
import com.concurso.web.DtosDiscursiva.CriterioView;
import com.concurso.web.DtosDiscursiva.EspelhoView;
import com.concurso.web.DtosDiscursiva.NotaRequest;
import com.concurso.web.DtosDiscursiva.NotaView;
import com.concurso.web.DtosDiscursiva.RespostaResumoView;
import com.concurso.web.DtosDiscursiva.RespostaView;
import com.concurso.web.DtosDiscursiva.TemaResumoView;
import com.concurso.web.DtosDiscursiva.TemaView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Treino de discursiva: temas, rascunhos, envio, espelho, autoavaliação e correção assistida.
 *
 * <p>Regras que valem no servidor (o frontend só reflete):</p>
 * <ul>
 *   <li>FREE envia no máximo {@code concurso.discursiva.free-por-semana} respostas por semana
 *       (semana de segunda a domingo, fuso de São Paulo); pago não tem limite de envios.</li>
 *   <li>Plano pago só abre temas dos certames contratados ({@link AcessoService#exigirEscopo}).</li>
 *   <li>Toda leitura de resposta filtra pelo dono; id de outro aluno vira 404.</li>
 *   <li>O espelho só sai depois do envio.</li>
 *   <li>Correção por IA: só plano com Tutor, na mesma cota diária do Tutor.</li>
 * </ul>
 */
@Service
public class DiscursivaService {

    private static final Logger log = LoggerFactory.getLogger(DiscursivaService.class);
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    /** Resposta apagada pelo aluno: sobra só a data de envio, para o limite semanal não ser burlado. */
    public static final String APAGADA = "APAGADA";
    public static final String RECURSO_DISCURSIVA = "discursiva";
    public static final String RECURSO_DISCURSIVA_IA = "discursiva-ia";

    private static final int MIN_CARACTERES_ENVIO = 20;

    private final DiscursivaTemaRepository temas;
    private final DiscursivaCriterioRepository criterios;
    private final DiscursivaRespostaRepository respostas;
    private final DiscursivaNotaRepository notas;
    private final com.concurso.repo.UsuarioRepository usuarios;
    private final AcessoService acesso;
    private final DeepSeekService ia;
    private final int freePorSemana;

    public DiscursivaService(DiscursivaTemaRepository temas, DiscursivaCriterioRepository criterios,
                             DiscursivaRespostaRepository respostas, DiscursivaNotaRepository notas,
                             com.concurso.repo.UsuarioRepository usuarios,
                             AcessoService acesso, DeepSeekService ia,
                             @Value("${concurso.discursiva.free-por-semana:2}") int freePorSemana) {
        this.temas = temas;
        this.criterios = criterios;
        this.respostas = respostas;
        this.notas = notas;
        this.usuarios = usuarios;
        this.acesso = acesso;
        this.ia = ia;
        this.freePorSemana = freePorSemana;
    }

    // ------------------------------------------------------------------
    // Acesso e catálogo
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public AcessoView acesso(Long usuarioId) {
        Plano plano = acesso.planoDe(usuarioId);
        Integer limite = limiteSemanal(plano);
        long enviadas = enviadasNaSemana(usuarioId);
        Integer restantes = limite == null ? null : (int) Math.max(0, limite - enviadas);
        return new AcessoView(plano.getCodigo(), limite, enviadas, restantes, plano.isTutorIa(),
                DiscursivaTexto.CARACTERES_POR_LINHA, DiscursivaTexto.MAX_CARACTERES);
    }

    @Transactional(readOnly = true)
    public List<CertameView> certames(Long usuarioId) {
        Set<String> escopo = acesso.certamesDe(usuarioId);
        Map<String, int[]> porCertame = new TreeMap<>();
        for (DiscursivaTema t : temas.findByAtivoTrueOrderByCertameAscOrdemAscIdAsc()) {
            int[] c = porCertame.computeIfAbsent(t.getCertame(), k -> new int[3]);
            c[0]++;
            if (DiscursivaTema.REDACAO.equals(t.getTipo())) {
                c[1]++;
            } else {
                c[2]++;
            }
        }
        List<CertameView> saida = new ArrayList<>();
        porCertame.forEach((certame, c) -> saida.add(new CertameView(certame, c[0], c[1], c[2],
                escopo.isEmpty() || escopo.contains(certame))));
        return saida;
    }

    @Transactional(readOnly = true)
    public List<TemaResumoView> temas(Long usuarioId, String certame, String ip) {
        String codigo = RegrasCertame.normalizar(certame);
        if (codigo == null) {
            throw new IllegalArgumentException("Informe o certame.");
        }
        acesso.exigirEscopo(usuarioId, List.of(codigo), ip);
        List<DiscursivaTema> lista = temas.findByAtivoTrueOrderByCertameAscOrdemAscIdAsc().stream()
                .filter(t -> t.getCertame().equals(codigo)).toList();
        List<DiscursivaResposta> minhas = respostas.findByUsuarioIdAndStatusOrderByEnviadaEmDescIdDesc(
                usuarioId, DiscursivaResposta.ENVIADA);
        Map<Long, List<DiscursivaResposta>> porTema = minhas.stream()
                .collect(Collectors.groupingBy(DiscursivaResposta::getTemaId));
        Set<Long> comRascunho = new HashSet<>();
        for (DiscursivaTema t : lista) {
            respostas.findFirstByUsuarioIdAndTemaIdAndStatusOrderByIdDesc(usuarioId, t.getId(),
                    DiscursivaResposta.RASCUNHO).ifPresent(r -> comRascunho.add(t.getId()));
        }
        return lista.stream().map(t -> resumo(t, porTema.getOrDefault(t.getId(), List.of()),
                comRascunho.contains(t.getId()))).toList();
    }

    @Transactional(readOnly = true)
    public TemaView tema(Long usuarioId, Long temaId, String ip) {
        DiscursivaTema tema = temaAcessivel(usuarioId, temaId, ip);
        List<DiscursivaResposta> enviadas = respostas
                .findByUsuarioIdAndTemaIdOrderByCriadaEmDescIdDesc(usuarioId, temaId).stream()
                .filter(r -> DiscursivaResposta.ENVIADA.equals(r.getStatus())).toList();
        Optional<DiscursivaResposta> rascunho = respostas
                .findFirstByUsuarioIdAndTemaIdAndStatusOrderByIdDesc(usuarioId, temaId,
                        DiscursivaResposta.RASCUNHO);
        return new TemaView(resumo(tema, enviadas, rascunho.isPresent()), tema.getEnunciado(),
                rascunho.map(r -> visao(r, tema, false)).orElse(null));
    }

    // ------------------------------------------------------------------
    // Escrita
    // ------------------------------------------------------------------

    @Transactional
    public RespostaView salvarRascunho(Long usuarioId, Long temaId, String texto, Integer tempo, String ip) {
        DiscursivaTema tema = temaAcessivel(usuarioId, temaId, ip);
        String limpo = validarTexto(texto);
        DiscursivaResposta r = respostas.findFirstByUsuarioIdAndTemaIdAndStatusOrderByIdDesc(
                usuarioId, temaId, DiscursivaResposta.RASCUNHO).orElseGet(() -> nova(usuarioId, temaId));
        preencher(r, limpo, tempo);
        respostas.save(r);
        return visao(r, tema, false);
    }

    @Transactional
    public RespostaView enviar(Long usuarioId, Long temaId, String texto, Integer tempo, String ip) {
        DiscursivaTema tema = temaAcessivel(usuarioId, temaId, ip);
        String limpo = validarTexto(texto);
        if (limpo.strip().length() < MIN_CARACTERES_ENVIO) {
            throw new IllegalArgumentException("Escreva um pouco mais antes de enviar (mínimo de "
                    + MIN_CARACTERES_ENVIO + " caracteres).");
        }
        // Sem a trava, envios simultâneos passavam todos pela contagem antes de o primeiro gravar.
        usuarios.travar(usuarioId);
        exigirDireitoDeEnviar(usuarioId, tema, ip);
        DiscursivaResposta r = respostas.findFirstByUsuarioIdAndTemaIdAndStatusOrderByIdDesc(
                usuarioId, temaId, DiscursivaResposta.RASCUNHO).orElseGet(() -> nova(usuarioId, temaId));
        preencher(r, limpo, tempo);
        r.setStatus(DiscursivaResposta.ENVIADA);
        r.setEnviadaEm(Instant.now());
        respostas.save(r);
        return visao(r, tema, true);
    }

    @Transactional(readOnly = true)
    public List<RespostaResumoView> historico(Long usuarioId, Long temaId) {
        List<DiscursivaResposta> lista = temaId == null
                ? respostas.findByUsuarioIdAndStatusOrderByEnviadaEmDescIdDesc(usuarioId,
                        DiscursivaResposta.ENVIADA)
                : respostas.findByUsuarioIdAndTemaIdOrderByCriadaEmDescIdDesc(usuarioId, temaId).stream()
                        .filter(r -> DiscursivaResposta.ENVIADA.equals(r.getStatus())).toList();
        Map<Long, DiscursivaTema> porId = new HashMap<>();
        temas.findAllById(lista.stream().map(DiscursivaResposta::getTemaId).collect(Collectors.toSet()))
                .forEach(t -> porId.put(t.getId(), t));
        List<RespostaResumoView> saida = new ArrayList<>();
        for (DiscursivaResposta r : lista) {
            DiscursivaTema t = porId.get(r.getTemaId());
            if (t != null) {
                saida.add(resumoResposta(r, t));
            }
        }
        return saida;
    }

    /** Leitura de uma resposta própria. Não exige o certame no plano: o texto é do aluno. */
    @Transactional(readOnly = true)
    public RespostaView resposta(Long usuarioId, Long respostaId) {
        DiscursivaResposta r = propria(usuarioId, respostaId);
        DiscursivaTema tema = temas.findById(r.getTemaId()).orElseThrow(naoEncontrada());
        return visao(r, tema, DiscursivaResposta.ENVIADA.equals(r.getStatus()));
    }

    @Transactional
    public RespostaView autoavaliar(Long usuarioId, Long respostaId, List<NotaRequest> pedidas) {
        DiscursivaResposta r = propria(usuarioId, respostaId);
        exigirEnviada(r);
        DiscursivaTema tema = temas.findById(r.getTemaId()).orElseThrow(naoEncontrada());
        List<DiscursivaCriterio> doTema = criterios.findByTemaIdOrderByOrdemAsc(tema.getId());
        Map<Long, DiscursivaCriterio> porId = doTema.stream()
                .collect(Collectors.toMap(DiscursivaCriterio::getId, c -> c));
        Map<Long, Integer> recebidas = new LinkedHashMap<>();
        for (NotaRequest n : pedidas) {
            DiscursivaCriterio c = porId.get(n.criterioId());
            if (c == null) {
                throw new IllegalArgumentException("Critério inválido para este tema.");
            }
            if (n.nota() < 0 || n.nota() > c.getPontosMax()) {
                throw new IllegalArgumentException("A nota de \"" + c.getNome() + "\" deve ficar entre 0 e "
                        + c.getPontosMax() + ".");
            }
            if (recebidas.put(c.getId(), n.nota()) != null) {
                throw new IllegalArgumentException("Critério repetido na autoavaliação.");
            }
        }
        if (recebidas.size() != doTema.size()) {
            throw new IllegalArgumentException("Dê uma nota para cada critério do espelho.");
        }
        notas.deleteByRespostaId(r.getId());
        int total = 0;
        for (Map.Entry<Long, Integer> e : recebidas.entrySet()) {
            notas.save(new DiscursivaNota(r.getId(), e.getKey(), e.getValue()));
            total += e.getValue();
        }
        r.setNotaTotal(total);
        r.setAutoavaliadaEm(Instant.now());
        respostas.save(r);
        return visao(r, tema, true);
    }

    /**
     * Rascunho some de vez. Resposta enviada vira lápide (texto, notas e correção apagados;
     * fica só a data do envio, que conta no limite semanal do FREE).
     */
    @Transactional
    public void excluir(Long usuarioId, Long respostaId) {
        DiscursivaResposta r = propria(usuarioId, respostaId);
        notas.deleteByRespostaId(r.getId());
        if (DiscursivaResposta.RASCUNHO.equals(r.getStatus())) {
            respostas.delete(r);
            return;
        }
        r.setStatus(APAGADA);
        r.setTexto("");
        r.setLinhas(0);
        r.setCaracteres(0);
        r.setPalavras(0);
        r.setNotaTotal(null);
        r.setAutoavaliadaEm(null);
        r.setCorrecaoIa(null);
        r.setCorrecaoIaEm(null);
        respostas.save(r);
    }

    // ------------------------------------------------------------------
    // Correção assistida por IA (plano com Tutor)
    // ------------------------------------------------------------------

    public RespostaView corrigirComIa(Long usuarioId, Long respostaId, String ip) {
        DiscursivaResposta r = propria(usuarioId, respostaId);
        exigirEnviada(r);
        DiscursivaTema tema = temas.findById(r.getTemaId()).orElseThrow(naoEncontrada());
        acesso.exigirEscopo(usuarioId, List.of(tema.getCertame()), ip);
        // 403 com CTA se o plano não tem Tutor ou a cota do dia acabou (mesma regra do chat).
        acesso.exigirTutor(usuarioId, ip);
        List<DiscursivaCriterio> doTema = criterios.findByTemaIdOrderByOrdemAsc(tema.getId());
        String retorno;
        try {
            retorno = ia.completar(PromptCorrecao.sistema(tema, doTema),
                    PromptCorrecao.usuario(r.getTexto()), 1100);
        } catch (IllegalStateException | IllegalArgumentException e) {
            // O detalhe do provedor já foi para o log dentro do DeepSeekService; o aluno recebe só isto.
            log.warn("Correção assistida de discursiva falhou (usuário {}): {}", usuarioId, e.getMessage());
            throw new AuthException(HttpStatus.BAD_GATEWAY,
                    "A correção assistida está indisponível agora. Tente novamente em instantes.");
        }
        if (retorno == null || retorno.isBlank()) {
            throw new AuthException(HttpStatus.BAD_GATEWAY,
                    "A correção assistida está indisponível agora. Tente novamente em instantes.");
        }
        acesso.registrarUsoTutor(usuarioId);
        return gravarCorrecao(r.getId(), usuarioId, retorno.strip());
    }

    private RespostaView gravarCorrecao(Long respostaId, Long usuarioId, String texto) {
        DiscursivaResposta r = propria(usuarioId, respostaId);
        r.setCorrecaoIa(texto);
        r.setCorrecaoIaEm(Instant.now());
        respostas.save(r);
        DiscursivaTema tema = temas.findById(r.getTemaId()).orElseThrow(naoEncontrada());
        return visao(r, tema, true);
    }

    // ------------------------------------------------------------------
    // Apoio
    // ------------------------------------------------------------------

    private Integer limiteSemanal(Plano plano) {
        return plano.pago() ? null : freePorSemana;
    }

    private Instant inicioDaSemana() {
        return LocalDate.now(FUSO).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay(FUSO).toInstant();
    }

    private long enviadasNaSemana(Long usuarioId) {
        Instant desde = inicioDaSemana();
        return respostas.countByUsuarioIdAndStatusInAndEnviadaEmGreaterThanEqual(usuarioId,
                List.of(DiscursivaResposta.ENVIADA, APAGADA), desde);
    }

    private void exigirDireitoDeEnviar(Long usuarioId, DiscursivaTema tema, String ip) {
        Integer limite = limiteSemanal(acesso.planoDe(usuarioId));
        if (limite != null && enviadasNaSemana(usuarioId) >= limite) {
            acesso.auditar(usuarioId, ip, RECURSO_DISCURSIVA, tema.getCertame(), false,
                    "limite semanal de discursiva do plano FREE");
            throw new AuthException(HttpStatus.TOO_MANY_REQUESTS,
                    "Você atingiu o limite de " + limite + " respostas de discursiva por semana do plano"
                            + " Gratuito. Seus rascunhos continuam salvos; o limite renova na segunda-feira."
                            + " Assine o Básico ou o Plus para enviar sem limite.");
        }
    }

    private DiscursivaTema temaAcessivel(Long usuarioId, Long temaId, String ip) {
        DiscursivaTema tema = temas.findById(temaId).filter(DiscursivaTema::isAtivo)
                .orElseThrow(naoEncontrada());
        acesso.exigirEscopo(usuarioId, List.of(tema.getCertame()), ip);
        return tema;
    }

    private DiscursivaResposta propria(Long usuarioId, Long respostaId) {
        return respostas.findByIdAndUsuarioId(respostaId, usuarioId)
                .filter(r -> !APAGADA.equals(r.getStatus()))
                .orElseThrow(naoEncontrada());
    }

    private static void exigirEnviada(DiscursivaResposta r) {
        if (!DiscursivaResposta.ENVIADA.equals(r.getStatus())) {
            throw new IllegalArgumentException("Envie a resposta antes de ver o espelho e se avaliar.");
        }
    }

    private static java.util.function.Supplier<RecursoNaoEncontradoException> naoEncontrada() {
        return () -> new RecursoNaoEncontradoException("Tema ou resposta não encontrado.");
    }

    private static String validarTexto(String texto) {
        String t = DiscursivaTexto.normalizar(texto);
        if (t.length() > DiscursivaTexto.MAX_CARACTERES) {
            throw new IllegalArgumentException("O texto passa de " + DiscursivaTexto.MAX_CARACTERES
                    + " caracteres, muito além do limite de qualquer tema.");
        }
        return t;
    }

    private static DiscursivaResposta nova(Long usuarioId, Long temaId) {
        DiscursivaResposta r = new DiscursivaResposta();
        r.setUsuarioId(usuarioId);
        r.setTemaId(temaId);
        r.setCriadaEm(Instant.now());
        return r;
    }

    private static void preencher(DiscursivaResposta r, String texto, Integer tempo) {
        DiscursivaTexto.Contagem c = DiscursivaTexto.contar(texto);
        r.setTexto(texto);
        r.setLinhas(c.linhas());
        r.setCaracteres(c.caracteres());
        r.setPalavras(c.palavras());
        // Cronômetro é informado pelo navegador: só guardamos um valor plausível (até 6 h).
        r.setTempoSegundos(tempo == null || tempo < 0 ? null : Math.min(tempo, 6 * 3600));
        r.setAtualizadaEm(Instant.now());
    }

    private TemaResumoView resumo(DiscursivaTema t, List<DiscursivaResposta> enviadas, boolean rascunho) {
        Integer melhor = enviadas.stream().map(DiscursivaResposta::getNotaTotal)
                .filter(n -> n != null).max(Integer::compare).orElse(null);
        return new TemaResumoView(t.getId(), t.getCodigo(), t.getCertame(), t.getTipo(), t.getFormacao(),
                t.getMateria(), t.getAssunto(), t.getTitulo(), t.getLimiteLinhas(), t.getLinhasMinimas(),
                t.getPontuacaoMaxima(),
                enviadas.size(), melhor, rascunho);
    }

    private RespostaResumoView resumoResposta(DiscursivaResposta r, DiscursivaTema t) {
        return new RespostaResumoView(r.getId(), t.getId(), t.getTitulo(), t.getCertame(), t.getTipo(),
                r.getStatus(), r.getLinhas(), r.getCaracteres(), r.getPalavras(), r.getTempoSegundos(),
                r.getCriadaEm(), r.getEnviadaEm(), r.getNotaTotal(), t.getPontuacaoMaxima());
    }

    private RespostaView visao(DiscursivaResposta r, DiscursivaTema tema, boolean comEspelho) {
        List<NotaView> notasView = r.getId() == null ? List.of()
                : notas.findByRespostaId(r.getId()).stream()
                        .map(n -> new NotaView(n.getCriterioId(), n.getNota())).toList();
        return new RespostaView(resumoResposta(r, tema), r.getTexto(), tema.getLimiteLinhas(), tema.getLinhasMinimas(), notasView,
                r.getCorrecaoIa(), r.getCorrecaoIaEm(), comEspelho ? espelho(tema) : null);
    }

    private EspelhoView espelho(DiscursivaTema t) {
        List<CriterioView> crit = criterios.findByTemaIdOrderByOrdemAsc(t.getId()).stream()
                .map(c -> new CriterioView(c.getId(), c.getOrdem(), c.getNome(), c.getDescricao(),
                        c.getPontosMax())).toList();
        List<String> erros = t.getErrosComuns() == null ? List.of()
                : Arrays.stream(t.getErrosComuns().split("\n")).map(String::strip)
                        .filter(s -> !s.isEmpty()).toList();
        return new EspelhoView(crit, t.getRespostaModelo(), erros, t.getFundamento());
    }
}
