package com.concurso.web;

import com.concurso.service.RateLimiter;
import com.concurso.service.ReporteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Reportar erro em questao (aluno) e fila de tratamento (admin). */
@RestController
public class ReporteController {

    private final ReporteService reportes;
    private final RateLimiter limiter;

    public ReporteController(ReporteService reportes, RateLimiter limiter) {
        this.reportes = reportes;
        this.limiter = limiter;
    }

    public record ReportarRequest(String motivo, String descricao) {
    }

    public record TratarRequest(String status, String resposta) {
    }

    @PostMapping("/api/questoes/{id}/reportar")
    public Map<String, Object> reportar(@PathVariable Long id, @RequestBody ReportarRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("reportar:" + usuarioId, 10);
        var r = reportes.reportar(usuarioId, id, request.motivo(), request.descricao());
        return Map.of("ok", true, "id", r.getId());
    }

    @GetMapping("/api/admin/reportes")
    public List<ReporteService.ReporteView> listar(
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin,
            @RequestParam(required = false, defaultValue = "ABERTO") String status) {
        exigirAdmin(admin);
        return reportes.listar(status);
    }

    @GetMapping("/api/admin/reportes/resumo")
    public Map<String, Object> resumo(@RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin) {
        exigirAdmin(admin);
        return Map.of("abertos", reportes.abertos());
    }

    @PostMapping("/api/admin/reportes/{id}")
    public Map<String, Object> tratar(@PathVariable Long id, @RequestBody TratarRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long adminId) {
        exigirAdmin(admin);
        limiter.exigir("admin-reportes:" + adminId, 120);
        reportes.tratar(id, request.status(), request.resposta());
        return Map.of("ok", true);
    }

    private static void exigirAdmin(Boolean admin) {
        if (!Boolean.TRUE.equals(admin)) {
            throw new AcessoNegadoException("Ação restrita ao administrador.");
        }
    }
}
