package com.concurso.web;

import com.concurso.service.RateLimiter;
import com.concurso.service.RevisaoQuestoesService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Modo de revisao: questoes ja respondidas por resultado, detalhe com gabarito, duvida e refazer. */
@RestController
public class RevisaoQuestoesController {

    private final RevisaoQuestoesService revisao;
    private final RateLimiter limiter;

    public RevisaoQuestoesController(RevisaoQuestoesService revisao, RateLimiter limiter) {
        this.revisao = revisao;
        this.limiter = limiter;
    }

    @GetMapping("/api/revisao-questoes")
    public RevisaoQuestoesService.PaginaRevisao listar(@RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String concurso,
                                                       @RequestParam(required = false) String materia,
                                                       @RequestParam(defaultValue = "0") int pagina,
                                                       @RequestParam(defaultValue = "20") int tamanho,
                                                       @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return revisao.listar(usuarioId, new RevisaoQuestoesService.Filtro(status, concurso, materia), pagina, tamanho);
    }

    @GetMapping("/api/revisao-questoes/{id}")
    public RevisaoQuestoesService.DetalheRevisao detalhe(@PathVariable Long id,
                                                         @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("revisao-detalhe:" + usuarioId, 120);
        return revisao.detalhe(usuarioId, id);
    }

    public record DuvidaRequest(Boolean duvida) {
    }

    @PutMapping("/api/questoes/{id}/duvida")
    public Map<String, Object> duvida(@PathVariable Long id, @RequestBody DuvidaRequest request,
                                      @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("duvida:" + usuarioId, 120);
        boolean marcada = revisao.marcarDuvida(usuarioId, id, Boolean.TRUE.equals(request.duvida()));
        return Map.of("duvida", marcada);
    }

    public record DuvidasRequest(List<Long> ids) {
    }

    /** Quais das questoes da sessao o aluno ja marcou como duvida (estado inicial do botao). */
    @PostMapping("/api/questoes/duvidas")
    public Map<String, Object> duvidas(@RequestBody DuvidasRequest request,
                                       @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        List<Long> ids = request.ids() == null ? List.of() : request.ids();
        if (ids.size() > 100) {
            throw new IllegalArgumentException("No máximo 100 questões por consulta.");
        }
        return Map.of("ids", revisao.duvidas(usuarioId, ids));
    }

    public record RefazerRequest(String status, String concurso, String materia, Integer quantidade, Boolean embaralhar) {
    }

    @PostMapping("/api/revisao-questoes/refazer")
    public List<Dtos.QuestionView> refazer(@RequestBody RefazerRequest request,
                                           @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("refazer:" + usuarioId, 30);
        return revisao.refazer(usuarioId,
                new RevisaoQuestoesService.Filtro(request.status(), request.concurso(), request.materia()),
                request.quantidade() == null ? 20 : request.quantidade(), !Boolean.FALSE.equals(request.embaralhar()));
    }
}
