package com.concurso.web;

import com.concurso.service.FunilService;
import com.concurso.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Funil de conversão.
 *
 * <p>{@code POST /api/publico/evento} é público (o interceptor já libera {@code /api/publico/**})
 * e responde 204 sempre que não for abuso: evento inválido é descartado em silêncio.
 * {@code GET /api/admin/funil} é só do administrador.</p>
 */
@RestController
public class FunilController {

    private final FunilService funil;
    private final RateLimiter limiter;

    public FunilController(FunilService funil, RateLimiter limiter) {
        this.funil = funil;
        this.limiter = limiter;
    }

    public record EventoRequest(String tipo, String visitante, String origem) {
    }

    @PostMapping("/api/publico/evento")
    public ResponseEntity<Void> evento(@RequestBody(required = false) EventoRequest corpo, HttpServletRequest requisicao) {
        limiter.exigir("funil:" + ClienteIp.de(requisicao), 30);
        if (corpo != null) {
            funil.registrar(corpo.tipo(), corpo.visitante(), corpo.origem());
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/admin/funil")
    public FunilService.Resumo resumo(
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin,
            @RequestParam(defaultValue = "30") int dias) {
        if (!Boolean.TRUE.equals(admin)) {
            throw new AcessoNegadoException("Ação restrita ao administrador.");
        }
        return funil.resumo(dias);
    }
}
