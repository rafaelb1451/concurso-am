package com.concurso.service;

import com.concurso.domain.Attempt;
import com.concurso.domain.SessaoEstudo;
import com.concurso.domain.Usuario;
import com.concurso.repo.AttemptRepository;
import com.concurso.repo.SessaoEstudoRepository;
import com.concurso.repo.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Exportação LGPD dos dados pessoais do próprio usuário. */
@Service
public class DadosPessoaisService {

    private final UsuarioRepository usuarios;
    private final AttemptRepository attempts;
    private final SessaoEstudoRepository estudos;

    public DadosPessoaisService(UsuarioRepository usuarios,
                                AttemptRepository attempts,
                                SessaoEstudoRepository estudos) {
        this.usuarios = usuarios;
        this.attempts = attempts;
        this.estudos = estudos;
    }

    private com.concurso.repo.PlanoEstudoRepository planos;
    private com.concurso.repo.ProgressoTopicoRepository progressoTopicos;
    private com.concurso.repo.RevisaoAgendadaRepository revisoes;
    private com.concurso.repo.MarcacaoQuestaoRepository marcacoes;
    private com.concurso.repo.ComentarioQuestaoRepository comentarios;

    private com.concurso.repo.DiscursivaRespostaRepository discursivas;

    @org.springframework.beans.factory.annotation.Autowired
    void setDiscursivas(com.concurso.repo.DiscursivaRespostaRepository discursivas) {
        this.discursivas = discursivas;
    }

    private com.concurso.repo.CurtidaComentarioRepository curtidas;
    private com.concurso.repo.DenunciaComentarioRepository denuncias;

    @org.springframework.beans.factory.annotation.Autowired
    void setReacoes(com.concurso.repo.CurtidaComentarioRepository curtidas,
                    com.concurso.repo.DenunciaComentarioRepository denuncias) {
        this.curtidas = curtidas;
        this.denuncias = denuncias;
    }

    @org.springframework.beans.factory.annotation.Autowired
    void setComentarios(com.concurso.repo.ComentarioQuestaoRepository comentarios) {
        this.comentarios = comentarios;
    }

    @org.springframework.beans.factory.annotation.Autowired
    void setMarcacoes(com.concurso.repo.MarcacaoQuestaoRepository marcacoes) {
        this.marcacoes = marcacoes;
    }

    @org.springframework.beans.factory.annotation.Autowired
    void setPlanejamento(com.concurso.repo.PlanoEstudoRepository planos,
                         com.concurso.repo.ProgressoTopicoRepository progressoTopicos,
                         com.concurso.repo.RevisaoAgendadaRepository revisoes) {
        this.planos = planos;
        this.progressoTopicos = progressoTopicos;
        this.revisoes = revisoes;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> exportar(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado."));

        Map<String, Object> perfil = new LinkedHashMap<>();
        perfil.put("nome", usuario.getNome());
        perfil.put("email", usuario.getEmail());
        perfil.put("emailVerificado", usuario.isEmailVerificado());
        perfil.put("criadaEm", usuario.getCriadaEm());

        List<Map<String, Object>> respostas = attempts.findByUsuarioIdOrderByCriadaEmDesc(usuarioId)
                .stream()
                .map(this::resposta)
                .toList();

        List<Map<String, Object>> sessoes = estudos.findByUsuarioIdOrderByCriadaEmDesc(usuarioId)
                .stream()
                .map(this::estudo)
                .toList();

        Map<String, Object> exportacao = new LinkedHashMap<>();
        exportacao.put("perfil", perfil);
        exportacao.put("respostas", respostas);
        exportacao.put("sessoesEstudo", sessoes);
        if (discursivas != null) {
            exportacao.put("discursiva", discursivas.findByUsuarioIdOrderByIdAsc(usuarioId).stream()
                    .filter(r -> !"APAGADA".equals(r.getStatus()))
                    .map(r -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("temaId", r.getTemaId());
                        m.put("status", r.getStatus());
                        m.put("texto", r.getTexto());
                        m.put("notaTotal", r.getNotaTotal());
                        m.put("correcaoIa", r.getCorrecaoIa());
                        m.put("criadaEm", r.getCriadaEm());
                        m.put("enviadaEm", r.getEnviadaEm());
                        return m;
                    }).toList());
        }
        if (marcacoes != null) {
            exportacao.put("questoesComDuvida", marcacoes.findByUsuarioId(usuarioId).stream()
                    .filter(com.concurso.domain.MarcacaoQuestao::isDuvida)
                    .map(m -> Map.<String, Object>of("questaoId", m.getQuestionId(), "marcadaEm", m.getAtualizadaEm()))
                    .toList());
        }
        if (comentarios != null) {
            exportacao.put("comentarios", comentarios.findByUsuarioId(usuarioId).stream()
                    .map(c -> Map.<String, Object>of("questaoId", c.getQuestionId(), "texto", c.getTexto(),
                            "criadoEm", c.getCriadoEm()))
                    .toList());
        }
        if (curtidas != null) {
            exportacao.put("curtidasEmComentarios", curtidas.findByUsuarioId(usuarioId).stream()
                    .map(c -> Map.<String, Object>of("comentarioId", c.getComentarioId(), "criadaEm", c.getCriadaEm()))
                    .toList());
        }
        if (denuncias != null) {
            exportacao.put("denunciasDeComentarios", denuncias.findByUsuarioId(usuarioId).stream()
                    .map(d -> Map.<String, Object>of("comentarioId", d.getComentarioId(),
                            "motivo", d.getMotivo() == null ? "" : d.getMotivo(),
                            "situacao", d.getStatus().name(), "criadaEm", d.getCriadaEm()))
                    .toList());
        }
        if (planos != null) {
            exportacao.put("planoEstudo", planos.findByUsuarioId(usuarioId).map(p -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("editalId", p.getEditalId());
                m.put("modo", p.getModo().name());
                m.put("minutosSemana", java.util.Arrays.stream(p.minutosSemana()).boxed().toList());
                m.put("blocoMinutos", p.getBlocoMinutos());
                m.put("lembreteEmail", p.isLembreteEmail());
                m.put("criadoEm", p.getCriadoEm());
                return m;
            }).orElse(null));
            exportacao.put("progressoEdital", progressoTopicos.findByUsuarioId(usuarioId).stream().map(p -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("editalId", p.getEditalId());
                m.put("topico", p.getChave());
                m.put("status", p.getStatus().name());
                m.put("estudadoEm", p.getEstudadoEm());
                return m;
            }).toList());
            exportacao.put("revisoes", revisoes.findByUsuarioId(usuarioId).stream().map(r -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("editalId", r.getEditalId());
                m.put("topico", r.getChave());
                m.put("etapaDias", r.getEtapa());
                m.put("devidaEm", r.getDevidaEm());
                m.put("feitaEm", r.getFeitaEm());
                return m;
            }).toList());
        }
        return exportacao;
    }

    private Map<String, Object> resposta(Attempt attempt) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("questaoId", attempt.getQuestionId());
        item.put("alternativa", attempt.getEscolhida());
        item.put("acertou", attempt.isAcertou());
        item.put("criadaEm", attempt.getCriadaEm());
        return item;
    }

    private Map<String, Object> estudo(SessaoEstudo sessao) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("materia", sessao.getMateria());
        item.put("duracaoSegundos", sessao.getDuracaoSegundos());
        item.put("tipo", sessao.getTipo());
        item.put("topico", sessao.getChave());
        item.put("criadaEm", sessao.getCriadaEm());
        return item;
    }
}
