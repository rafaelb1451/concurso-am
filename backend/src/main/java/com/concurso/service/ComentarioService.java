package com.concurso.service;

import com.concurso.domain.ComentarioQuestao;
import com.concurso.domain.CurtidaComentario;
import com.concurso.domain.DenunciaComentario;
import com.concurso.domain.Usuario;
import com.concurso.repo.ComentarioQuestaoRepository;
import com.concurso.repo.CurtidaComentarioRepository;
import com.concurso.repo.DenunciaComentarioRepository;
import com.concurso.repo.QuestionRepository;
import com.concurso.repo.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Comentarios dos alunos nas questoes: qualquer aluno logado le, responde, curte e denuncia;
 * so' o autor (ou o admin) apaga. Resposta tem um nivel so'.
 */
@Service
public class ComentarioService {

    static final int MAX_TEXTO = 1000;
    static final int MAX_MOTIVO = 300;
    /** Dono do comentario cujo autor saiu, mas que ficou no lugar para as respostas dos outros alunos. */
    private static final long SEM_AUTOR = 0L;
    private static final String TEXTO_REMOVIDO = "Comentário removido pelo autor.";

    private final ComentarioQuestaoRepository comentarios;
    private final CurtidaComentarioRepository curtidas;
    private final DenunciaComentarioRepository denuncias;
    private final QuestionRepository questoes;
    private final UsuarioRepository usuarios;

    public ComentarioService(ComentarioQuestaoRepository comentarios, CurtidaComentarioRepository curtidas,
                             DenunciaComentarioRepository denuncias, QuestionRepository questoes,
                             UsuarioRepository usuarios) {
        this.comentarios = comentarios;
        this.curtidas = curtidas;
        this.denuncias = denuncias;
        this.questoes = questoes;
        this.usuarios = usuarios;
    }

    public record ComentarioView(Long id, Long respostaDe, String autor, String texto, Instant criadoEm,
                                 boolean meu, boolean podeApagar, long curtidas, boolean curtiu,
                                 boolean denunciado, boolean removido) {
    }

    public record CurtidaView(long curtidas, boolean curtiu) {
    }

    public record DenunciaView(Long id, Long comentarioId, Long questaoId, String autor, String texto,
                               String motivo, String status, Instant criadaEm, Instant resolvidaEm) {
    }

    /** Comentarios principais (mais novos primeiro), cada um seguido das suas respostas (mais antigas primeiro). */
    @Transactional(readOnly = true)
    public List<ComentarioView> listar(Long questaoId, Long usuarioId, boolean admin) {
        List<ComentarioQuestao> principais =
                comentarios.findTop100ByQuestionIdAndParentIdIsNullOrderByCriadoEmDesc(questaoId);
        if (principais.isEmpty()) {
            return List.of();
        }
        List<ComentarioQuestao> respostas = comentarios.findByParentIdInOrderByCriadoEmAsc(
                principais.stream().map(ComentarioQuestao::getId).toList());
        Map<Long, List<ComentarioQuestao>> respostasPor = respostas.stream()
                .collect(Collectors.groupingBy(ComentarioQuestao::getParentId));
        List<ComentarioQuestao> todos = new ArrayList<>();
        for (ComentarioQuestao p : principais) {
            todos.add(p);
            todos.addAll(respostasPor.getOrDefault(p.getId(), List.of()));
        }
        List<Long> ids = todos.stream().map(ComentarioQuestao::getId).toList();
        Map<Long, Long> totalCurtidas = new java.util.HashMap<>();
        Set<Long> minhasCurtidas = new HashSet<>();
        for (CurtidaComentario c : curtidas.findByComentarioIdIn(ids)) {
            totalCurtidas.merge(c.getComentarioId(), 1L, Long::sum);
            if (c.getUsuarioId().equals(usuarioId)) {
                minhasCurtidas.add(c.getComentarioId());
            }
        }
        Set<Long> minhasDenuncias = denuncias
                .findByComentarioIdInAndUsuarioIdAndStatus(ids, usuarioId, DenunciaComentario.Status.ABERTA)
                .stream().map(DenunciaComentario::getComentarioId).collect(Collectors.toSet());
        Map<Long, Usuario> autores = usuarios.findAllById(
                        todos.stream().map(ComentarioQuestao::getUsuarioId).distinct().toList())
                .stream().collect(Collectors.toMap(Usuario::getId, Function.identity()));
        return todos.stream().map(c -> {
            boolean meu = c.getUsuarioId().equals(usuarioId);
            Usuario a = autores.get(c.getUsuarioId());
            return new ComentarioView(c.getId(), c.getParentId(), autor(a == null ? null : a.getNome()),
                    c.getTexto(), c.getCriadoEm(), meu, meu || admin, totalCurtidas.getOrDefault(c.getId(), 0L),
                    minhasCurtidas.contains(c.getId()), minhasDenuncias.contains(c.getId()), removido(c));
        }).toList();
    }

    @Transactional
    public ComentarioView criar(Long usuarioId, Long questaoId, String texto, Long respostaDe) {
        if (!questoes.existsById(questaoId)) {
            throw new IllegalArgumentException("Questão não encontrada.");
        }
        String t = texto == null ? "" : texto.strip();
        if (t.isEmpty()) {
            throw new IllegalArgumentException("Escreva o comentário.");
        }
        if (t.length() > MAX_TEXTO) {
            throw new IllegalArgumentException("O comentário passa de " + MAX_TEXTO + " caracteres.");
        }
        ComentarioQuestao c = new ComentarioQuestao();
        c.setQuestionId(questaoId);
        c.setUsuarioId(usuarioId);
        c.setTexto(t);
        if (respostaDe != null) {
            ComentarioQuestao pai = comentarios.findById(respostaDe)
                    .orElseThrow(() -> new IllegalArgumentException("Comentário não encontrado."));
            if (!pai.getQuestionId().equals(questaoId)) {
                throw new IllegalArgumentException("Comentário não encontrado.");
            }
            // Um nivel so': responder a uma resposta anexa ao comentario principal.
            c.setParentId(pai.getParentId() != null ? pai.getParentId() : pai.getId());
        }
        comentarios.save(c);
        Usuario a = usuarios.findById(usuarioId).orElse(null);
        return new ComentarioView(c.getId(), c.getParentId(), autor(a == null ? null : a.getNome()), c.getTexto(),
                c.getCriadoEm(), true, true, 0, false, false, false);
    }

    /** Curtir/descurtir (alterna). */
    @Transactional
    public CurtidaView curtir(Long usuarioId, Long comentarioId) {
        exigirComAutor(comentarioId);
        var atual = curtidas.findByComentarioIdAndUsuarioId(comentarioId, usuarioId);
        boolean curtiu;
        if (atual.isPresent()) {
            curtidas.delete(atual.get());
            curtiu = false;
        } else {
            CurtidaComentario c = new CurtidaComentario();
            c.setComentarioId(comentarioId);
            c.setUsuarioId(usuarioId);
            curtidas.save(c);
            curtiu = true;
        }
        curtidas.flush();
        return new CurtidaView(curtidas.countByComentarioId(comentarioId), curtiu);
    }

    @Transactional
    public void denunciar(Long usuarioId, Long comentarioId, String motivo) {
        ComentarioQuestao c = exigirComAutor(comentarioId);
        if (c.getUsuarioId().equals(usuarioId)) {
            throw new IllegalArgumentException("Você não pode denunciar o seu próprio comentário.");
        }
        if (denuncias.existsByComentarioIdAndUsuarioIdAndStatus(comentarioId, usuarioId,
                DenunciaComentario.Status.ABERTA)) {
            throw new IllegalArgumentException("Você já denunciou este comentário. Estamos analisando.");
        }
        DenunciaComentario d = new DenunciaComentario();
        d.setComentarioId(comentarioId);
        d.setUsuarioId(usuarioId);
        String m = motivo == null ? "" : motivo.strip();
        d.setMotivo(m.isEmpty() ? null : m.substring(0, Math.min(m.length(), MAX_MOTIVO)));
        denuncias.save(d);
    }

    @Transactional
    public void apagar(Long id, Long usuarioId, boolean admin) {
        ComentarioQuestao c = exigir(id);
        if (!admin && !c.getUsuarioId().equals(usuarioId)) {
            throw new IllegalArgumentException("Você só pode apagar os seus comentários.");
        }
        if (c.getUsuarioId().equals(usuarioId)) {
            removerDoAutor(c);
        } else {
            remover(c); // moderacao: sai o comentario com as respostas
        }
    }

    // ---- moderacao (admin) ----

    @Transactional(readOnly = true)
    public List<DenunciaView> listarDenuncias(String status) {
        List<DenunciaComentario> lista = status == null || status.isBlank() || "TODOS".equalsIgnoreCase(status)
                ? denuncias.findTop200ByOrderByCriadaEmDesc()
                : denuncias.findTop200ByStatusOrderByCriadaEmDesc(statusDenuncia(status));
        Map<Long, ComentarioQuestao> porId = comentarios.findAllById(
                        lista.stream().map(DenunciaComentario::getComentarioId).distinct().toList())
                .stream().collect(Collectors.toMap(ComentarioQuestao::getId, Function.identity()));
        Map<Long, Usuario> autores = usuarios.findAllById(
                        porId.values().stream().map(ComentarioQuestao::getUsuarioId).distinct().toList())
                .stream().collect(Collectors.toMap(Usuario::getId, Function.identity()));
        return lista.stream().map(d -> {
            ComentarioQuestao c = porId.get(d.getComentarioId());
            Usuario a = c == null ? null : autores.get(c.getUsuarioId());
            return new DenunciaView(d.getId(), d.getComentarioId(), c == null ? null : c.getQuestionId(),
                    c == null ? null : autor(a == null ? null : a.getNome()), c == null ? null : c.getTexto(),
                    d.getMotivo(), d.getStatus().name(), d.getCriadaEm(), d.getResolvidaEm());
        }).toList();
    }

    @Transactional(readOnly = true)
    public long denunciasAbertas() {
        return denuncias.countByStatus(DenunciaComentario.Status.ABERTA);
    }

    /** acao: REMOVER (apaga o comentario e suas respostas) ou DESCARTAR (mantem o comentario). */
    @Transactional
    public void tratarDenuncia(Long id, String acao) {
        DenunciaComentario d = denuncias.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Denúncia não encontrada."));
        String a = acao == null ? "" : acao.trim().toUpperCase(Locale.ROOT);
        if (a.equals("REMOVER")) {
            comentarios.findById(d.getComentarioId()).ifPresent(this::remover);
        } else if (a.equals("DESCARTAR")) {
            for (DenunciaComentario aberta : denuncias.findByComentarioIdAndStatus(d.getComentarioId(),
                    DenunciaComentario.Status.ABERTA)) {
                aberta.setStatus(DenunciaComentario.Status.DESCARTADA);
                aberta.setResolvidaEm(Instant.now());
            }
        } else {
            throw new IllegalArgumentException("Ação inválida.");
        }
    }

    // ---- LGPD ----

    /** Apaga tudo do aluno: comentarios, curtidas e denuncias feitas. Respostas de outros alunos ficam. */
    @Transactional
    public void excluirDoUsuario(Long usuarioId) {
        for (ComentarioQuestao c : comentarios.findByUsuarioId(usuarioId)) {
            if (comentarios.existsById(c.getId())) {
                removerDoAutor(c);
            }
        }
        curtidas.deleteByUsuarioId(usuarioId);
        denuncias.deleteByUsuarioId(usuarioId);
    }

    private void remover(ComentarioQuestao c) {
        for (ComentarioQuestao r : comentarios.findByParentId(c.getId())) {
            limparDependencias(r.getId());
            comentarios.delete(r);
        }
        limparDependencias(c.getId());
        comentarios.delete(c);
    }

    /**
     * O autor apaga o proprio comentario (ou exclui a conta): o texto e a ligacao com ele somem. Se outros
     * alunos responderam, fica so' um marcador no lugar, para as respostas deles nao se perderem.
     */
    private void removerDoAutor(ComentarioQuestao c) {
        Long autorId = c.getUsuarioId();
        boolean temRespostaDeOutro = false;
        for (ComentarioQuestao r : comentarios.findByParentId(c.getId())) {
            if (r.getUsuarioId().equals(autorId)) {
                limparDependencias(r.getId());
                comentarios.delete(r);
            } else {
                temRespostaDeOutro = true;
            }
        }
        limparDependencias(c.getId());
        if (temRespostaDeOutro) {
            c.setUsuarioId(SEM_AUTOR);
            c.setTexto(TEXTO_REMOVIDO);
            comentarios.save(c);
            return;
        }
        comentarios.delete(c);
        // era a ultima resposta de um marcador: o marcador nao tem mais por que existir
        if (c.getParentId() != null) {
            comentarios.flush();
            comentarios.findById(c.getParentId())
                    .filter(p -> removido(p) && comentarios.findByParentId(p.getId()).isEmpty())
                    .ifPresent(comentarios::delete);
        }
    }

    private static boolean removido(ComentarioQuestao c) {
        return c.getUsuarioId() == SEM_AUTOR;
    }

    private ComentarioQuestao exigirComAutor(Long id) {
        ComentarioQuestao c = exigir(id);
        if (removido(c)) {
            throw new IllegalArgumentException("Comentário não encontrado.");
        }
        return c;
    }

    private void limparDependencias(Long comentarioId) {
        curtidas.deleteByComentarioId(comentarioId);
        denuncias.deleteByComentarioId(comentarioId);
    }

    private ComentarioQuestao exigir(Long id) {
        return comentarios.findById(id).orElseThrow(() -> new IllegalArgumentException("Comentário não encontrado."));
    }

    private static DenunciaComentario.Status statusDenuncia(String valor) {
        try {
            return DenunciaComentario.Status.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Status inválido.");
        }
    }

    /** Privacidade: aparecem so' o primeiro nome e a inicial do ultimo sobrenome. */
    static String autor(String nome) {
        if (nome == null || nome.isBlank()) {
            return "Aluno";
        }
        String[] partes = nome.strip().split("\\s+");
        // conta Google sem nome guarda o e-mail no campo: nunca exibir
        if (partes[0].contains("@")) {
            return "Aluno";
        }
        if (partes.length == 1 || partes[partes.length - 1].contains("@")) {
            return partes[0];
        }
        return partes[0] + " " + partes[partes.length - 1].substring(0, 1).toUpperCase() + ".";
    }
}
