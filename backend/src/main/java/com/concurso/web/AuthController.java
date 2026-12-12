package com.concurso.web;

import com.concurso.service.AuthService;
import com.concurso.service.DadosPessoaisService;
import com.concurso.service.ExclusaoContaService;
import com.concurso.service.RateLimiter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Cadastro, login, logout e dados do usuario autenticado. */
@RestController
@RequestMapping("/api")
public class AuthController {

    private static final long UMA_HORA_MS = 60 * 60 * 1000L;

    private final AuthService auth;
    private final DadosPessoaisService dados;
    private final ExclusaoContaService exclusao;
    private final RateLimiter limiter;
    private final com.concurso.service.GoogleTokenVerifier google;
    private final com.concurso.service.ReporteService reportes;

    public AuthController(AuthService auth, DadosPessoaisService dados, ExclusaoContaService exclusao,
                          RateLimiter limiter, com.concurso.service.GoogleTokenVerifier google,
                          com.concurso.service.ReporteService reportes) {
        this.reportes = reportes;
        this.auth = auth;
        this.dados = dados;
        this.exclusao = exclusao;
        this.limiter = limiter;
        this.google = google;
    }

    @PostMapping("/cadastro")
    @ResponseStatus(HttpStatus.CREATED)
    public Dtos.AuthView cadastrar(@Valid @RequestBody Dtos.CadastroRequest request,
                                   jakarta.servlet.http.HttpServletRequest requisicao,
                                   jakarta.servlet.http.HttpServletResponse resposta) {
        limiter.exigir("cadastro:" + ClienteIp.de(requisicao), 5);
        limiter.exigir("cadastro-h:" + ClienteIp.de(requisicao), 20, UMA_HORA_MS);
        return comCookie(auth.cadastrar(request.nome(), request.email(), request.senha(),
                request.aceitouTermos(), request.aceitouPrivacidade()), requisicao, resposta);
    }

    private static Dtos.AuthView comCookie(Dtos.AuthView view, jakarta.servlet.http.HttpServletRequest req,
                                           jakarta.servlet.http.HttpServletResponse res) {
        if (view != null && view.token() != null) {
            SessaoCookie.gravar(req, res, view.token());
        }
        return view;
    }

    /** Login ou cadastro via Google: recebe o ID token do Google e devolve a sessao. */
    @PostMapping("/google")
    public Dtos.AuthView google(@Valid @RequestBody Dtos.GoogleRequest request,
                                jakarta.servlet.http.HttpServletRequest requisicao,
                                jakarta.servlet.http.HttpServletResponse resposta) {
        limiter.exigir("google:" + ClienteIp.de(requisicao), 20);
        return comCookie(auth.entrarComGoogle(google.verificar(request.credential())), requisicao, resposta);
    }

    @PostMapping("/login")
    public Dtos.AuthView login(@Valid @RequestBody Dtos.LoginRequest request,
                               jakarta.servlet.http.HttpServletRequest requisicao,
                               jakarta.servlet.http.HttpServletResponse resposta) {
        limiter.exigir("login:" + ClienteIp.de(requisicao), 10);
        // contra password spraying lento: teto por hora por IP e por e-mail alvo (vindo de qualquer IP)
        limiter.exigir("login-h:" + ClienteIp.de(requisicao), 60, UMA_HORA_MS);
        if (request.email() != null) {
            limiter.exigir("login-email-h:" + request.email().strip().toLowerCase(), 30, UMA_HORA_MS);
        }
        return comCookie(auth.login(request.email(), request.senha()), requisicao, resposta);
    }

    @PostMapping("/verificar-email")
    public Map<String, Object> verificarEmail(@Valid @RequestBody Dtos.VerificarEmailRequest request,
                                               jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("verificar-email:" + ClienteIp.de(requisicao), 10);
        auth.verificarEmail(request.token());
        return Map.of("ok", true);
    }

    @PostMapping("/reenviar-verificacao")
    public Map<String, Object> reenviarVerificacao(
            @RequestBody Dtos.SolicitarResetRequest request,
            jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("reenviar-verificacao:" + ClienteIp.de(requisicao), 3);
        auth.reenviarVerificacao(request.email());
        return Map.of("ok", true);
    }

    @PostMapping("/solicitar-reset")
    public Map<String, Object> solicitarReset(
            @Valid @RequestBody Dtos.SolicitarResetRequest request,
            jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("solicitar-reset:" + ClienteIp.de(requisicao), 5);
        limiter.exigir("solicitar-reset-h:" + ClienteIp.de(requisicao), 15, UMA_HORA_MS);
        auth.solicitarReset(request.email());
        return Map.of("ok", true);
    }

    @PostMapping("/resetar-senha")
    public Map<String, Object> resetarSenha(@Valid @RequestBody Dtos.ResetSenhaRequest request,
                                              jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("resetar-senha:" + ClienteIp.de(requisicao), 5);
        auth.resetarSenha(request.token(), request.novaSenha());
        return Map.of("ok", true);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(jakarta.servlet.http.HttpServletRequest requisicao,
                                      jakarta.servlet.http.HttpServletResponse resposta) {
        auth.logout(SessaoCookie.token(requisicao));
        SessaoCookie.apagar(requisicao, resposta);
        return Map.of("ok", true);
    }

    @GetMapping("/usuario")
    public Dtos.UsuarioView usuario(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return auth.porId(usuarioId);
    }

    @PostMapping("/usuario/alterar-email")
    public Map<String, Object> alterarEmail(
            @Valid @RequestBody Dtos.AlterarEmailRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        limiter.exigir("alterar-email:" + usuarioId, 5);
        auth.solicitarAlteracaoEmail(usuarioId, request.senha(), request.credential(), request.novoEmail());
        return Map.of("ok", true);
    }

    @PostMapping("/usuario/senha")
    public Dtos.AuthView definirSenha(@RequestBody Dtos.DefinirSenhaRequest request,
                                      @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                      jakarta.servlet.http.HttpServletRequest requisicao,
                                      jakarta.servlet.http.HttpServletResponse resposta) {
        limiter.exigir("definir-senha:" + usuarioId, 5);
        return comCookie(auth.definirSenha(usuarioId, request.senhaAtual(), request.credential(),
                request.novaSenha()), requisicao, resposta);
    }

    @PostMapping("/usuario/confirmar-email")
    public Map<String, Object> confirmarAlteracaoEmail(
            @Valid @RequestBody Dtos.VerificarEmailRequest request,
            jakarta.servlet.http.HttpServletRequest requisicao) {
        limiter.exigir("confirmar-email:" + ClienteIp.de(requisicao), 10);
        auth.confirmarAlteracaoEmail(request.token());
        return Map.of("ok", true);
    }

    @GetMapping("/usuario/dados")
    public Map<String, Object> dados(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return dados.exportar(usuarioId);
    }

    @PostMapping("/usuario/excluir")
    public Map<String, Object> excluir(
            @Valid @RequestBody Dtos.ConfirmarSenhaRequest request,
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
            jakarta.servlet.http.HttpServletRequest requisicao,
            jakarta.servlet.http.HttpServletResponse resposta) {
        limiter.exigir("excluir-conta:" + usuarioId, 3);
        auth.excluirConta(usuarioId, request.senha(), request.credential());
        reportes.anonimizar(usuarioId);
        auth.logout(SessaoCookie.token(requisicao));
        SessaoCookie.apagar(requisicao, resposta);
        return Map.of("ok", true);
    }

    /**
     * Direito ao esquecimento (LGPD): apaga a conta do usuário logado e todos os dados.
     *
     * <p>Diferente de {@code POST /api/usuario/excluir} (que exige senha/credencial), este endpoint
     * é simples — o usuário já está autenticado — e remove também assinaturas, certames, auditoria,
     * uso do Tutor e eventos de pagamento. A exclusão apaga as sessões (logout) e o {@code TokenConta}.
     * Um admin pode excluir a própria conta normalmente.</p>
     */
    @DeleteMapping("/conta")
    public Map<String, Object> excluirConta(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
            jakarta.servlet.http.HttpServletRequest requisicao,
            jakarta.servlet.http.HttpServletResponse resposta) {
        limiter.exigir("excluir-conta:" + usuarioId, 3);
        exclusao.excluir(usuarioId);
        SessaoCookie.apagar(requisicao, resposta);
        reportes.anonimizar(usuarioId);
        return Map.of("ok", true);
    }


    @ExceptionHandler(com.concurso.service.AuthException.class)
    public ResponseEntity<Map<String, String>> erroDeAutenticacao(com.concurso.service.AuthException ex) {
        return ResponseEntity.status(ex.getStatus()).body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> erroDeValidacao(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .findFirst()
                .orElse("requisicao invalida");
        return ResponseEntity.badRequest().body(Map.of("message", msg));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> erroDeEntrada(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }
}
