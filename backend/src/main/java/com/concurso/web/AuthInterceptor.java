package com.concurso.web;

import com.concurso.domain.Usuario;
import com.concurso.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;

/**
 * Exige autenticacao em {@code /api/**}, exceto cadastro e login. Deixa no request os atributos
 * {@code usuarioId} e {@code admin} para os controllers.
 */
public class AuthInterceptor implements HandlerInterceptor {

    public static final String ATTR_USUARIO_ID = "usuarioId";
    public static final String ATTR_ADMIN = "admin";

    private final AuthService auth;

    public AuthInterceptor(AuthService auth) {
        this.auth = auth;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        String caminho = request.getServletPath();

        if ("/error".equals(caminho) || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (publico(caminho, request.getMethod())) {
            // Material publico continua anonimo; se houver token valido, aproveitamos para
            // aplicar o escopo do plano na listagem/detalhe (sem exigir login).
            if ("GET".equalsIgnoreCase(request.getMethod()) && materialPublico(caminho)) {
                auth.autenticar(SessaoCookie.token(request)).ifPresent(usuario -> {
                    request.setAttribute(ATTR_USUARIO_ID, usuario.getId());
                    request.setAttribute(ATTR_ADMIN, usuario.isAdmin());
                });
            }
            return true;
        }

        String doCabecalho = extrairToken(request);
        String token = doCabecalho != null ? doCabecalho : SessaoCookie.ler(request);
        Optional<Usuario> usuario = auth.autenticar(token);
        if (usuario.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Não autenticado.\"}");
            return false;
        }

        // CSRF: sessão vinda do cookie só altera estado com o cabeçalho próprio do app
        boolean leitura = "GET".equalsIgnoreCase(request.getMethod()) || "HEAD".equalsIgnoreCase(request.getMethod());
        if (doCabecalho == null && !leitura && request.getHeader(SessaoCookie.CABECALHO_APP) == null) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Requisição recusada. Recarregue a página e tente de novo.\"}");
            return false;
        }
        // migração: navegador que ainda manda o token antigo (localStorage) ganha o cookie
        if (doCabecalho != null && request.getHeader(SessaoCookie.CABECALHO_APP) != null
                && SessaoCookie.ler(request) == null) {
            SessaoCookie.gravar(request, response, doCabecalho);
        }

        request.setAttribute(ATTR_USUARIO_ID, usuario.get().getId());
        request.setAttribute(ATTR_ADMIN, usuario.get().isAdmin());
        return true;
    }

    private static boolean publico(String caminho, String metodo) {
        // pratica gratuita: sem conta, limitada no proprio controller
        if (caminho.startsWith("/api/publico") && ("POST".equalsIgnoreCase(metodo) || "GET".equalsIgnoreCase(metodo))) {
            return true;
        }
        // webhook do gateway: publico, protegido pelo token no header
        if ("POST".equalsIgnoreCase(metodo) && "/api/webhooks/pagbank".equals(caminho)) {
            return true;
        }
        // catalogo de planos: publico para a pagina de precos
        if ("GET".equalsIgnoreCase(metodo) && "/api/planos".equals(caminho)) {
            return true;
        }
        // material de estudo: lista e DETALHE por slug sao publicos. As exportacoes
        // (/{slug}/pdf e /{slug}/mapa-mental) sao autenticadas e continuam sob a regra geral.
        if ("GET".equalsIgnoreCase(metodo) && materialPublico(caminho)) {
            return true;
        }
        if (!"POST".equalsIgnoreCase(metodo)) {
            return false;
        }
        return "/api/google".equals(caminho)
                || "/api/cadastro".equals(caminho)
                || "/api/login".equals(caminho)
                || "/api/verificar-email".equals(caminho)
                || "/api/reenviar-verificacao".equals(caminho)
                || "/api/solicitar-reset".equals(caminho)
                || "/api/resetar-senha".equals(caminho)
                || "/api/usuario/confirmar-email".equals(caminho);
    }

    /** Lista (/api/materiais) ou detalhe com exatamente um segmento (/api/materiais/{slug}). */
    private static boolean materialPublico(String caminho) {
        if ("/api/materiais".equals(caminho)) {
            return true;
        }
        String prefixo = "/api/materiais/";
        if (!caminho.startsWith(prefixo)) {
            return false;
        }
        String resto = caminho.substring(prefixo.length());
        return !resto.isEmpty() && resto.indexOf('/') < 0;
    }

    private static String extrairToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return header.substring(7).trim();
        }
        return null;
    }
}
