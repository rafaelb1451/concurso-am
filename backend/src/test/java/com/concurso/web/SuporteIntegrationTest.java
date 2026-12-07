package com.concurso.web;

import com.concurso.domain.Usuario;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.SenhaHash;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Central de ajuda: contato com o suporte por e-mail, para visitante e aluno logado. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:suporte;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "concurso.seed.arquivo=questoes.json",
                "concurso.seed.extra-arquivo=",
                "concurso.seed.certames-arquivo=",
                "concurso.materiais.arquivo=",
                "spring.mail.host=smtp.teste.local",
                "spring.mail.username=robo@qb.test",
                "spring.mail.password=x",
                "concurso.email.remetente=robo@qb.test",
                "concurso.suporte.email=suporte@qb.test"
        })
class SuporteIntegrationTest {

    @LocalServerPort
    private int porta;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private UsuarioRepository usuarios;

    @MockitoBean
    private JavaMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void prepararMail() {
        clearInvocations(mail);
        when(mail.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
    }

    private HttpResponse<String> chamar(String metodo, String caminho, String corpo, String token, String ip)
            throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + porta + caminho))
                .header("Content-Type", "application/json")
                .header("X-Forwarded-For", ip)
                .method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8));
        if (token != null) {
            b.header("Authorization", "Bearer " + token);
        }
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String login() throws Exception {
        String email = "aluno-" + System.nanoTime() + "@qb.test";
        Usuario u = new Usuario();
        u.setNome("Aluno Teste");
        u.setEmail(email);
        u.setSenhaHash(SenhaHash.gerar("Test123456"));
        u.setEmailVerificado(true);
        usuarios.save(u);
        HttpResponse<String> r = chamar("POST", "/api/login",
                "{\"email\":\"" + email + "\",\"senha\":\"Test123456\"}", null, "10.0.0.1");
        assertEquals(200, r.statusCode(), r.body());
        return mapper.readTree(r.body()).get("token").asString();
    }

    private MimeMessage enviado() {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void infoEhPublicaENaoVazaSegredo() throws Exception {
        HttpResponse<String> r = chamar("GET", "/api/publico/suporte", null, null, "10.0.1.1");
        assertEquals(200, r.statusCode(), r.body());
        JsonNode j = mapper.readTree(r.body());
        assertTrue(j.get("envioDisponivel").asBoolean());
        assertEquals("robo@qb.test", j.get("email").asString(), "mostra o endereço do site, não o destino");
        assertTrue(!r.body().contains("suporte@qb.test"), "o destino do suporte não pode vazar");
        assertTrue(!r.body().contains("password") && !r.body().contains("\"x\""));
    }

    @Test
    void visitanteEnviaComReplyToEAssuntoSemQuebraDeLinha() throws Exception {
        HttpResponse<String> r = chamar("POST", "/api/publico/suporte/contato",
                "{\"email\":\"visitante@exemplo.com\",\"assunto\":\"Dúvida\\r\\nBcc: x@y.com\","
                        + "\"mensagem\":\"Como funciona a prática grátis?\"}", null, "10.0.2.1");
        assertEquals(200, r.statusCode(), r.body());

        MimeMessage m = enviado();
        assertEquals("suporte@qb.test", m.getRecipients(Message.RecipientType.TO)[0].toString());
        assertEquals("visitante@exemplo.com", m.getReplyTo()[0].toString());
        assertTrue(m.getSubject().startsWith("[Suporte] Dúvida"));
        assertTrue(!m.getSubject().contains("\n") && m.getRecipients(Message.RecipientType.BCC) == null);
        String texto = (String) m.getContent();
        assertTrue(texto.contains("Como funciona a prática grátis?"));
        assertTrue(texto.contains("visitante (sem login)"));
    }

    @Test
    void alunoLogadoLevaIdEPlanoEUsaOEmailDaConta() throws Exception {
        String token = login();
        HttpResponse<String> r = chamar("POST", "/api/publico/suporte/contato",
                "{\"assunto\":\"Pagamento\",\"mensagem\":\"Paguei o Pix e o plano não mudou.\"}", token, "10.0.3.1");
        assertEquals(200, r.statusCode(), r.body());

        MimeMessage m = enviado();
        assertTrue(m.getReplyTo()[0].toString().startsWith("aluno-"));
        String texto = (String) m.getContent();
        assertTrue(texto.matches("(?s).*Conta: #\\d+ \\(aluno-.*"), texto);
        assertTrue(texto.contains("Plano: FREE"), texto);
    }

    @Test
    void validaEntrada() throws Exception {
        String ip = "10.0.4.1";
        assertEquals(400, chamar("POST", "/api/publico/suporte/contato",
                "{\"email\":\"sem-arroba\",\"assunto\":\"Oi\",\"mensagem\":\"Mensagem longa o bastante\"}", null, ip)
                .statusCode());
        assertEquals(400, chamar("POST", "/api/publico/suporte/contato",
                "{\"email\":\"a@b.com\",\"assunto\":\"Assunto\",\"mensagem\":\"curta\"}", null, "10.0.4.2")
                .statusCode());
        assertEquals(400, chamar("POST", "/api/publico/suporte/contato",
                "{\"email\":\"a@b.com\",\"assunto\":\"Assunto\",\"mensagem\":\"" + "x".repeat(4_001) + "\"}",
                null, "10.0.4.3").statusCode());
        verify(mail, never()).send(any(MimeMessage.class));
    }

    @Test
    void honeypotDescartaEmSilencio() throws Exception {
        HttpResponse<String> r = chamar("POST", "/api/publico/suporte/contato",
                "{\"email\":\"bot@spam.com\",\"assunto\":\"Promo\",\"mensagem\":\"Compre já, oferta imperdível\","
                        + "\"site\":\"http://spam\"}", null, "10.0.5.1");
        assertEquals(200, r.statusCode());
        verify(mail, never()).send(any(MimeMessage.class));
    }

    @Test
    void limitePorIp() throws Exception {
        String corpo = "{\"email\":\"a@b.com\",\"assunto\":\"Assunto\",\"mensagem\":\"Mensagem longa o bastante\"}";
        for (int i = 0; i < SuporteController.POR_MINUTO; i++) {
            assertEquals(200, chamar("POST", "/api/publico/suporte/contato", corpo, null, "10.0.6.1").statusCode());
        }
        assertEquals(429, chamar("POST", "/api/publico/suporte/contato", corpo, null, "10.0.6.1").statusCode());
    }
}
