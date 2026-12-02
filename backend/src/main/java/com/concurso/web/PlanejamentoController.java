package com.concurso.web;

import com.concurso.service.RateLimiter;
import com.concurso.service.planejamento.EditalService;
import com.concurso.service.planejamento.EditalTopicosSync;
import com.concurso.service.planejamento.EstatisticasEstudoService;
import com.concurso.service.planejamento.PlanoEstudoService;
import com.concurso.web.DtosPlanejamento.CronogramaView;
import com.concurso.web.DtosPlanejamento.EditalAdminRequest;
import com.concurso.web.DtosPlanejamento.EditalDetalheView;
import com.concurso.web.DtosPlanejamento.EditalResumoView;
import com.concurso.web.DtosPlanejamento.EstatisticasView;
import com.concurso.web.DtosPlanejamento.HojeView;
import com.concurso.web.DtosPlanejamento.PlanoRequest;
import com.concurso.web.DtosPlanejamento.PlanoView;
import com.concurso.web.DtosPlanejamento.ProgressoRequest;
import com.concurso.web.DtosPlanejamento.ProgressoView;
import com.concurso.web.DtosPlanejamento.SessaoRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Planejamento de estudos. Rotas publicas (catalogo e estrutura do edital, sem dados do aluno) em
 * {@code /api/publico/editais}; o resto exige sessao e sempre opera sobre o usuario da sessao —
 * nenhum endpoint aceita id de usuario vindo do cliente.
 */
@RestController
public class PlanejamentoController {

    private final EditalService editais;
    private final EditalTopicosSync sync;
    private final PlanoEstudoService planos;
    private final EstatisticasEstudoService estatisticas;
    private final RateLimiter limiter;

    public PlanejamentoController(EditalService editais, EditalTopicosSync sync, PlanoEstudoService planos,
                                  EstatisticasEstudoService estatisticas, RateLimiter limiter) {
        this.editais = editais;
        this.sync = sync;
        this.planos = planos;
        this.estatisticas = estatisticas;
        this.limiter = limiter;
    }

    // ---------------------------------------------------------------- publico

    @GetMapping("/api/publico/editais")
    public List<EditalResumoView> listar(@RequestParam(required = false) String area,
                                         @RequestParam(required = false) String uf,
                                         @RequestParam(required = false) String escolaridade,
                                         @RequestParam(required = false) String situacao,
                                         @RequestParam(required = false) String busca,
                                         jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("publico-editais:" + ClienteIp.de(requisicao), 60);
        if (busca != null && busca.length() > 80) {
            throw new IllegalArgumentException("Busca muito longa.");
        }
        return editais.listar(new EditalService.Filtro(area, uf, escolaridade, situacao, busca));
    }

    @GetMapping("/api/publico/editais/{certame}")
    public EditalDetalheView estruturaPublica(@PathVariable String certame,
                                              jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("publico-editais:" + ClienteIp.de(requisicao), 60);
        return editais.detalhe(certame, null);
    }

    // ---------------------------------------------------------------- edital do aluno

    @GetMapping("/api/editais/{certame}")
    public EditalDetalheView detalhe(@PathVariable String certame,
                                     @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return editais.detalhe(certame, usuarioId);
    }

    @PostMapping("/api/editais/{certame}/progresso")
    public ProgressoView progresso(@PathVariable String certame, @RequestBody ProgressoRequest request,
                                   @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("progresso:" + usuarioId, 120);
        return editais.marcar(usuarioId, certame, request.chave(), request.status());
    }

    // ---------------------------------------------------------------- plano e cronograma

    @GetMapping("/api/plano-estudo")
    public Map<String, Object> plano(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("plano", planos.obter(usuarioId).orElse(null));
        return corpo;
    }

    @PutMapping("/api/plano-estudo")
    public PlanoView salvarPlano(@RequestBody PlanoRequest request,
                                 @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("plano:" + usuarioId, 20);
        return planos.salvar(usuarioId, request);
    }

    @DeleteMapping("/api/plano-estudo")
    public Map<String, Object> excluirPlano(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        planos.excluir(usuarioId);
        return Map.of("ok", true);
    }

    @GetMapping("/api/plano-estudo/cronograma")
    public CronogramaView cronograma(@RequestParam(defaultValue = "14") int dias,
                                     @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return planos.cronograma(usuarioId, dias);
    }

    @GetMapping("/api/plano-estudo/hoje")
    public HojeView hoje(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return planos.hoje(usuarioId);
    }

    public record ConcluirTopicoRequest(String chave) {
    }

    @PostMapping("/api/plano-estudo/topicos/concluir")
    public ProgressoView concluirTopico(@RequestBody ConcluirTopicoRequest request,
                                        @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("progresso:" + usuarioId, 120);
        return planos.concluirTopico(usuarioId, request.chave());
    }

    @PostMapping("/api/revisoes/{id}/concluir")
    public Map<String, Object> concluirRevisao(@PathVariable Long id,
                                               @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("progresso:" + usuarioId, 120);
        planos.concluirRevisao(usuarioId, id);
        return Map.of("ok", true);
    }

    @PostMapping("/api/plano-estudo/sessoes")
    public Map<String, Object> sessao(@RequestBody SessaoRequest request,
                                      @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("sessao:" + usuarioId, 30);
        planos.registrarSessao(usuarioId, request);
        return Map.of("ok", true);
    }

    @GetMapping("/api/plano-estudo/estatisticas")
    public EstatisticasView estatisticas(@RequestParam(required = false) String certame,
                                         @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return estatisticas.calcular(usuarioId, certame);
    }

    // ---------------------------------------------------------------- admin

    @PutMapping("/api/admin/editais/{certame}")
    public EditalResumoView atualizarEdital(@PathVariable String certame, @RequestBody EditalAdminRequest request,
                                            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin,
                                            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long adminId) {
        exigirAdmin(admin);
        limiter.exigir("admin-editais:" + adminId, 60);
        return editais.atualizar(certame, request);
    }

    @PostMapping("/api/admin/editais/{certame}/sincronizar")
    public Map<String, Object> sincronizar(@PathVariable String certame,
                                           @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin) {
        exigirAdmin(admin);
        var r = sync.sincronizar(editais.edital(certame));
        return Map.of("ativos", r.ativos(), "criados", r.criados(), "desativados", r.desativados());
    }

    private static void exigirAdmin(Boolean admin) {
        if (!Boolean.TRUE.equals(admin)) {
            throw new AcessoNegadoException("Ação restrita ao administrador.");
        }
    }
}
