package com.concurso.web;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

/**
 * Sessão do navegador em cookie HttpOnly: o JavaScript da página não lê o token, então um XSS
 * não consegue roubá-lo (ao contrário do localStorage).
 *
 * <p>CSRF: o cookie é SameSite=Lax e, além disso, o {@link AuthInterceptor} exige o cabeçalho
 * {@value #CABECALHO_APP} em toda requisição que altera estado autenticada pelo cookie. Um site de
 * terceiros não consegue enviar cabeçalho próprio sem passar pelo CORS, que não está liberado.</p>
 *
 * <p>O {@code Authorization: Bearer} continua aceito (scripts de teste, clientes antigos).</p>
 */
public final class SessaoCookie {

    public static final String NOME = "qb_sessao";
    public static final String CABECALHO_APP = "X-QB";
    private static final Duration VALIDADE = Duration.ofDays(30);

    private SessaoCookie() {
    }

    public static void gravar(HttpServletRequest req, HttpServletResponse res, String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        res.addHeader(HttpHeaders.SET_COOKIE, base(req, token).maxAge(VALIDADE).build().toString());
    }

    public static void apagar(HttpServletRequest req, HttpServletResponse res) {
        res.addHeader(HttpHeaders.SET_COOKIE, base(req, "").maxAge(0).build().toString());
    }

    public static String ler(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie c : cookies) {
            if (NOME.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                return c.getValue();
            }
        }
        return null;
    }

    /** Token do cabeçalho Authorization (Bearer) ou, se não houver, do cookie. */
    public static String token(HttpServletRequest req) {
        String header = req.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return header.substring(7).trim();
        }
        return ler(req);
    }

    private static ResponseCookie.ResponseCookieBuilder base(HttpServletRequest req, String valor) {
        return ResponseCookie.from(NOME, valor)
                .httpOnly(true)
                .secure(req.isSecure())
                .sameSite("Lax")
                .path("/");
    }
}
