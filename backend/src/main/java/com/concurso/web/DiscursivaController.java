package com.concurso.web;

import com.concurso.service.DiscursivaService;
import com.concurso.service.RateLimiter;
import com.concurso.web.DtosDiscursiva.AcessoView;
import com.concurso.web.DtosDiscursiva.AutoavaliacaoRequest;
import com.concurso.web.DtosDiscursiva.CertameView;
import com.concurso.web.DtosDiscursiva.RespostaResumoView;
import com.concurso.web.DtosDiscursiva.RespostaView;
import com.concurso.web.DtosDiscursiva.TemaResumoView;
import com.concurso.web.DtosDiscursiva.TemaView;
import com.concurso.web.DtosDiscursiva.TextoRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Treino de discursiva. Tudo exige sessão (padrão {@code /api/**} do AuthInterceptor) e a mutação
 * pelo cookie exige o cabeçalho {@code X-QB}. Não há rota pública: o espelho nunca sai fora do app.
 */
@RestController
@RequestMapping("/api/discursiva")
public class DiscursivaController {

    private static final int LEITURAS_POR_MINUTO = 120;
    private static final int ESCRITAS_POR_MINUTO = 40;
    /** A correção por IA gasta saldo do provedor: teto bem menor que o da cota diária. */
    private static final int IA_POR_MINUTO = 4;

    private final DiscursivaService service;
    private final RateLimiter limiter;

    public DiscursivaController(DiscursivaService service, RateLimiter limiter) {
        this.service = service;
        this.limiter = limiter;
    }

    @GetMapping("/acesso")
    public AcessoView acesso(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("discursiva-r:" + usuarioId, LEITURAS_POR_MINUTO);
        return service.acesso(usuarioId);
    }

    @GetMapping("/certames")
    public List<CertameView> certames(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("discursiva-r:" + usuarioId, LEITURAS_POR_MINUTO);
        return service.certames(usuarioId);
    }

    @GetMapping("/temas")
    public List<TemaResumoView> temas(@RequestParam String certame,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId, HttpServletRequest req) {
        limiter.exigir("discursiva-r:" + usuarioId, LEITURAS_POR_MINUTO);
        return service.temas(usuarioId, certame, ClienteIp.de(req));
    }

    @GetMapping("/temas/{id}")
    public TemaView tema(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId, HttpServletRequest req) {
        limiter.exigir("discursiva-r:" + usuarioId, LEITURAS_POR_MINUTO);
        return service.tema(usuarioId, id, ClienteIp.de(req));
    }

    @PutMapping("/temas/{id}/rascunho")
    public RespostaView rascunho(@PathVariable Long id, @Valid @RequestBody TextoRequest corpo,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId, HttpServletRequest req) {
        limiter.exigir("discursiva-w:" + usuarioId, ESCRITAS_POR_MINUTO);
        return service.salvarRascunho(usuarioId, id, corpo.texto(), corpo.tempoSegundos(), ClienteIp.de(req));
    }

    @PostMapping("/temas/{id}/respostas")
    public RespostaView enviar(@PathVariable Long id, @Valid @RequestBody TextoRequest corpo,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId, HttpServletRequest req) {
        limiter.exigir("discursiva-w:" + usuarioId, ESCRITAS_POR_MINUTO);
        return service.enviar(usuarioId, id, corpo.texto(), corpo.tempoSegundos(), ClienteIp.de(req));
    }

    /** Histórico de tentativas enviadas (todas, ou só as de um tema). */
    @GetMapping("/respostas")
    public List<RespostaResumoView> historico(@RequestParam(required = false) Long temaId,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("discursiva-r:" + usuarioId, LEITURAS_POR_MINUTO);
        return service.historico(usuarioId, temaId);
    }

    @GetMapping("/respostas/{id}")
    public RespostaView resposta(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("discursiva-r:" + usuarioId, LEITURAS_POR_MINUTO);
        return service.resposta(usuarioId, id);
    }

    @PutMapping("/respostas/{id}/autoavaliacao")
    public RespostaView autoavaliar(@PathVariable Long id, @Valid @RequestBody AutoavaliacaoRequest corpo,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("discursiva-w:" + usuarioId, ESCRITAS_POR_MINUTO);
        return service.autoavaliar(usuarioId, id, corpo.notas());
    }

    @PostMapping("/respostas/{id}/correcao-ia")
    public RespostaView correcaoIa(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId, HttpServletRequest req) {
        limiter.exigir("discursiva-ia:" + usuarioId, IA_POR_MINUTO);
        return service.corrigirComIa(usuarioId, id, ClienteIp.de(req));
    }

    @DeleteMapping("/respostas/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("discursiva-w:" + usuarioId, ESCRITAS_POR_MINUTO);
        service.excluir(usuarioId, id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> erroDeValidacao(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(Map.of("message",
                "Texto ausente ou grande demais (máximo de 12000 caracteres)."));
    }
}
