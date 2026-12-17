package com.concurso.web;

import com.concurso.service.ComentarioService;
import com.concurso.service.RateLimiter;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Comentarios dos alunos nas questoes (ler, comentar, responder, curtir, denunciar) e moderacao do admin. */
@RestController
public class ComentarioController {

    private final ComentarioService comentarios;
    private final RateLimiter limiter;

    public ComentarioController(ComentarioService comentarios, RateLimiter limiter) {
        this.comentarios = comentarios;
        this.limiter = limiter;
    }

    /** {@code respostaDe}: id do comentario respondido (opcional). */
    public record ComentarioRequest(String texto, Long respostaDe) {
    }

    public record DenunciaRequest(String motivo) {
    }

    public record TratarRequest(String acao) {
    }

    @GetMapping("/api/questoes/{id}/comentarios")
    public List<ComentarioService.ComentarioView> listar(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin) {
        return comentarios.listar(id, usuarioId, Boolean.TRUE.equals(admin));
    }

    @PostMapping("/api/questoes/{id}/comentarios")
    public ComentarioService.ComentarioView criar(@PathVariable Long id, @RequestBody ComentarioRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("comentar:" + usuarioId, 10);
        return comentarios.criar(usuarioId, id, request.texto(), request.respostaDe());
    }

    @PostMapping("/api/comentarios/{id}/curtir")
    public ComentarioService.CurtidaView curtir(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("curtir-comentario:" + usuarioId, 60);
        return comentarios.curtir(usuarioId, id);
    }

    @PostMapping("/api/comentarios/{id}/denunciar")
    public Map<String, Object> denunciar(@PathVariable Long id, @RequestBody DenunciaRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("denunciar-comentario:" + usuarioId, 10);
        comentarios.denunciar(usuarioId, id, request.motivo());
        return Map.of("ok", true);
    }

    @DeleteMapping("/api/comentarios/{id}")
    public Map<String, Object> apagar(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin) {
        comentarios.apagar(id, usuarioId, Boolean.TRUE.equals(admin));
        return Map.of("ok", true);
    }

    @GetMapping("/api/admin/comentarios/denuncias")
    public List<ComentarioService.DenunciaView> denuncias(
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin,
            @RequestParam(required = false, defaultValue = "ABERTA") String status) {
        exigirAdmin(admin);
        return comentarios.listarDenuncias(status);
    }

    @PostMapping("/api/admin/comentarios/denuncias/{id}")
    public Map<String, Object> tratar(@PathVariable Long id, @RequestBody TratarRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_ADMIN) Boolean admin,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long adminId) {
        exigirAdmin(admin);
        limiter.exigir("admin-denuncias:" + adminId, 120);
        comentarios.tratarDenuncia(id, request.acao());
        return Map.of("ok", true);
    }

    private static void exigirAdmin(Boolean admin) {
        if (!Boolean.TRUE.equals(admin)) {
            throw new AcessoNegadoException("Ação restrita ao administrador.");
        }
    }
}
