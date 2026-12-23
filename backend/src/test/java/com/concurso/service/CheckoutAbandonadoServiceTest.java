package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:checkoutabandonado;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "concurso.seed.arquivo=questoes.json",
        "concurso.seed.extra-arquivo=",
        "concurso.seed.certames-arquivo=",
        "concurso.materiais.arquivo=",
        "spring.mail.host=smtp.teste.local",
        "spring.mail.username=robo@qb.test",
        "spring.mail.password=x",
        "concurso.email.remetente=robo@qb.test"
})
class CheckoutAbandonadoServiceTest {

    @Autowired
    private CheckoutAbandonadoService servico;
    @Autowired
    private AssinaturaRepository assinaturas;
    @Autowired
    private UsuarioRepository usuarios;
    @Autowired
    private PlanoRepository planos;

    @MockitoBean
    private JavaMailSender mail;

    @BeforeEach
    void preparar() {
        assinaturas.deleteAll();
        clearInvocations(mail);
        when(mail.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
    }

    private Usuario aluno(String nome, boolean verificado) {
        Usuario u = new Usuario();
        u.setNome(nome);
        u.setEmail(nome.toLowerCase() + "-" + System.nanoTime() + "@qb.test");
        u.setSenhaHash("x");
        u.setEmailVerificado(verificado);
        return usuarios.save(u);
    }

    private Assinatura assinatura(Usuario u, String gateway, StatusAssinatura status, long horasAtras) {
        Assinatura a = new Assinatura();
        a.setUsuarioId(u.getId());
        a.setPlanoId(planos.findByCodigo("PLUS").orElseThrow().getId());
        a.setGateway(gateway);
        a.setStatus(status);
        a.setCriadaEm(Instant.now().minus(Duration.ofHours(horasAtras)));
        return assinaturas.save(a);
    }

    @Test
    void avisaUmaVezSoQuemAbandonouNaJanela() throws Exception {
        Usuario abandonou = aluno("Abandonou", true);
        Assinatura alvo = assinatura(abandonou, "pagbank", StatusAssinatura.PENDENTE, 30);
        assinatura(abandonou, "pagbank", StatusAssinatura.PENDENTE, 40); // segunda tentativa: 1 e-mail só

        assinatura(aluno("Recente", true), "pagbank", StatusAssinatura.PENDENTE, 2);        // < 24 h
        assinatura(aluno("Antigo", true), "pagbank", StatusAssinatura.PENDENTE, 100);       // > 72 h
        assinatura(aluno("Manual", true), "manual", StatusAssinatura.PENDENTE, 30);       // concessão
        assinatura(aluno("NaoVerificado", false), "pagbank", StatusAssinatura.PENDENTE, 30);
        Usuario pagou = aluno("Pagou", true);
        assinatura(pagou, "pagbank", StatusAssinatura.PENDENTE, 30);
        Assinatura ativa = assinatura(pagou, "pagbank", StatusAssinatura.ATIVA, 20);
        ativa.setPeriodoFim(Instant.now().plus(Duration.ofDays(20)));
        assinaturas.save(ativa);

        assertEquals(1, servico.enviarLembretes());
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mail, times(1)).send(captor.capture());
        MimeMessage m = captor.getValue();
        assertEquals(abandonou.getEmail(), m.getAllRecipients()[0].toString());
        assertTrue(m.getSubject().contains("pela metade"));
        assertNotNull(assinaturas.findById(alvo.getId()).orElseThrow().getLembreteCheckoutEm());

        // segunda rodada: ninguém recebe de novo
        assertEquals(0, servico.enviarLembretes());
        verify(mail, times(1)).send(org.mockito.ArgumentMatchers.any(MimeMessage.class));

        // novo checkout abandonado do mesmo aluno dentro de 30 dias também não gera outro e-mail
        Assinatura nova = assinatura(abandonou, "pagbank", StatusAssinatura.PENDENTE, 25);
        assertEquals(0, servico.enviarLembretes());
        assertNull(assinaturas.findById(nova.getId()).orElseThrow().getLembreteCheckoutEm());
    }
}
