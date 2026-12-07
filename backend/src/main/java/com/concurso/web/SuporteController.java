package com.concurso.web;

import com.concurso.domain.Usuario;
import com.concurso.service.AcessoService;
import com.concurso.service.AuthService;
import com.concurso.service.EmailService;
import com.concurso.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Central de ajuda: "Falar com o suporte" por e-mail.
 *
 * <p>Fica em {@code /api/publico/**} porque o visitante (landing, prática grátis) também escreve.
 * Se houver sessão válida, a mensagem leva id, e-mail da conta e plano do aluno — mas só quando a
 * sessão vem do {@code Authorization} ou do cookie <b>com</b> o cabeçalho {@code X-QB} (um site de
 * terceiros não consegue mandar mensagem "em nome" do aluno logado).</p>
 *
 * <p>Anti-abuso: limite por IP e por usuário, tamanho máximo, quebra de linha proibida no assunto
 * (injeção de cabeçalho) e honeypot {@code site} — se vier preenchido, respondemos 200 e
 * descartamos em silêncio, para o robô não aprender a contornar.</p>
 */
@RestController
@RequestMapping("/api/publico/suporte")
public class SuporteController {

    private static final Logger log = LoggerFactory.getLogger(SuporteController.class);

    static final int MAX_ASSUNTO = 120;
    static final int MAX_MENSAGEM = 4_000;
    static final int MAX_NOME = 80;
    static final int POR_MINUTO = 3;

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]{1,64}@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final EmailService email;
    private final AuthService auth;
    private final AcessoService acesso;
    private final RateLimiter limiter;

    public SuporteController(EmailService email, AuthService auth, AcessoService acesso, RateLimiter limiter) {
        this.email = email;
        this.auth = auth;
        this.acesso = acesso;
        this.limiter = limiter;
    }

    public record ContatoRequest(String nome, String email, String assunto, String mensagem, String site) {
    }

    /** Diz ao frontend se o formulário funciona ou se deve oferecer só o {@code mailto:}. */
    @GetMapping
    public Map<String, Object> info() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("envioDisponivel", email.configurado() && email.emailSuporte() != null);
        // o destino (SUPORTE_EMAIL) pode ser pessoal: o público só vê o endereço do site
        r.put("email", email.emailContatoPublico());
        return r;
    }

    @PostMapping("/contato")
    public Map<String, Object> contato(@RequestBody ContatoRequest corpo, HttpServletRequest request) {
        String ip = ClienteIp.de(request);
        limiter.exigir("suporte:ip:" + ip, POR_MINUTO);

        if (corpo.site() != null && !corpo.site().isBlank()) {
            log.info("Suporte: honeypot preenchido, mensagem descartada (ip {})", ip);
            return Map.of("ok", true);
        }

        Optional<Usuario> usuario = usuarioDaSessao(request);
        usuario.ifPresent(u -> limiter.exigir("suporte:usuario:" + u.getId(), POR_MINUTO));

        String nome = limpar(corpo.nome());
        if (nome.isEmpty() && usuario.isPresent()) {
            nome = usuario.get().getNome();
        }
        if (nome.length() > MAX_NOME) {
            throw new IllegalArgumentException("Nome muito longo (máximo " + MAX_NOME + " caracteres).");
        }

        String replyTo = limpar(corpo.email());
        if (replyTo.isEmpty() && usuario.isPresent()) {
            replyTo = usuario.get().getEmail();
        }
        if (replyTo.length() > 254 || !EMAIL.matcher(replyTo).matches()) {
            throw new IllegalArgumentException("Informe um e-mail válido para receber a resposta.");
        }

        String assunto = limpar(corpo.assunto());
        if (assunto.length() < 3) {
            throw new IllegalArgumentException("Escreva o assunto (pelo menos 3 caracteres).");
        }
        if (assunto.length() > MAX_ASSUNTO) {
            throw new IllegalArgumentException("Assunto muito longo (máximo " + MAX_ASSUNTO + " caracteres).");
        }

        String mensagem = corpo.mensagem() == null ? "" : corpo.mensagem().strip();
        if (mensagem.length() < 10) {
            throw new IllegalArgumentException("Conte um pouco mais na mensagem (pelo menos 10 caracteres).");
        }
        if (mensagem.length() > MAX_MENSAGEM) {
            throw new IllegalArgumentException("Mensagem muito longa (máximo " + MAX_MENSAGEM + " caracteres).");
        }

        StringBuilder texto = new StringBuilder();
        texto.append(mensagem).append("\n\n-----\n");
        texto.append("Nome: ").append(nome.isEmpty() ? "(não informado)" : nome).append('\n');
        texto.append("Responder para: ").append(replyTo).append('\n');
        if (usuario.isPresent()) {
            Usuario u = usuario.get();
            texto.append("Conta: #").append(u.getId()).append(" (").append(u.getEmail()).append(")\n");
            texto.append("Plano: ").append(plano(u.getId())).append('\n');
        } else {
            texto.append("Conta: visitante (sem login)\n");
        }
        texto.append("Enviado em: ")
                .append(ZonedDateTime.now(ZoneId.of("America/Sao_Paulo")).format(DATA)).append('\n');
        String origem = request.getHeader("Referer");
        if (origem != null && !origem.isBlank()) {
            texto.append("Página: ").append(limpar(origem.length() > 200 ? origem.substring(0, 200) : origem))
                    .append('\n');
        }

        email.contatoSuporte(replyTo, assunto, texto.toString());
        log.info("Suporte: contato enviado ({})", usuario.map(u -> "usuario " + u.getId()).orElse("visitante"));
        return Map.of("ok", true);
    }

    private Optional<Usuario> usuarioDaSessao(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        boolean bearer = header != null && header.regionMatches(true, 0, "Bearer ", 0, 7);
        if (!bearer && request.getHeader(SessaoCookie.CABECALHO_APP) == null) {
            return Optional.empty();
        }
        return auth.autenticar(SessaoCookie.token(request));
    }

    private String plano(Long usuarioId) {
        try {
            var p = acesso.planoDe(usuarioId);
            return p == null ? "?" : p.getCodigo();
        } catch (RuntimeException e) {
            return "?";
        }
    }

    /** Uma linha só: sem CR/LF nem controle (o assunto vira cabeçalho do e-mail). */
    private static String limpar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replaceAll("[\\p{Cntrl}]+", " ").strip();
    }
}
