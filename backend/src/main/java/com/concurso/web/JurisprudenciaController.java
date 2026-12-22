package com.concurso.web;

import com.concurso.service.JurisprudenciaService;
import com.concurso.service.RateLimiter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Jurisprudencia dos tribunais superiores: <b>somente leitura e autenticada</b>
 * (cai no padrao {@code /api/**} do AuthInterceptor, sem excecao publica).
 *
 * <p>Nao ha rota de escrita — o conteudo entra pelo seed
 * {@code seed-jurisprudencia.json}.</p>
 */
@RestController
@RequestMapping("/api/jurisprudencias")
public class JurisprudenciaController {

    /** Mesmo teto das rotas de conteudo (ex.: lista de materiais). */
    private static final int CONSULTAS_POR_MINUTO = 120;

    private final JurisprudenciaService jurisprudencias;
    private final RateLimiter limiter;

    public JurisprudenciaController(JurisprudenciaService jurisprudencias, RateLimiter limiter) {
        this.jurisprudencias = jurisprudencias;
        this.limiter = limiter;
    }

    @GetMapping
    public Dtos.JurisprudenciaPaginaView listar(
            @RequestParam(required = false) String tribunal,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String materia,
            @RequestParam(required = false) String situacao,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer ano,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("jurisprudencias:" + usuarioId, CONSULTAS_POR_MINUTO);
        return jurisprudencias.listar(tribunal, tipo, materia, situacao, q, ano, pagina, tamanho);
    }

    @GetMapping("/vitrine")
    public List<Dtos.JurisprudenciaView> vitrine(
            @RequestParam(defaultValue = "18") int quantidade,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("jurisprudencias:" + usuarioId, CONSULTAS_POR_MINUTO);
        return jurisprudencias.vitrine(quantidade);
    }

    @GetMapping("/filtros")
    public Dtos.JurisprudenciaFiltrosView filtros(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("jurisprudencias:" + usuarioId, CONSULTAS_POR_MINUTO);
        return jurisprudencias.filtros();
    }
}
