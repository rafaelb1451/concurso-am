package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Aviso diario de "acesso terminando" (Pix nao renova sozinho) e entrega dos avisos do webhook. */
@ExtendWith(MockitoExtension.class)
class AvisosCobrancaServiceTest {

    @Mock private EmailService email;
    @Mock private UsuarioRepository usuarios;
    @Mock private AssinaturaRepository assinaturas;
    @Mock private PlanoRepository planos;

    private AvisosCobrancaService service;

    @BeforeEach
    void setUp() {
        service = new AvisosCobrancaService(email, usuarios, assinaturas, planos);
        Usuario aluno = new Usuario();
        aluno.setId(7L);
        aluno.setNome("Aluno");
        aluno.setEmail("aluno@qb.test");
        lenient().when(usuarios.findById(7L)).thenReturn(Optional.of(aluno));
        lenient().when(planos.findById(1L)).thenReturn(Optional.empty());
    }

    private static Assinatura assinatura(long id, StatusAssinatura status, String sub, Duration falta) {
        Assinatura a = new Assinatura();
        try {
            var campo = Assinatura.class.getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(a, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        a.setUsuarioId(7L);
        a.setPlanoId(1L);
        a.setStatus(status);
        a.setGatewaySubscriptionId(sub);
        a.setPeriodoFim(Instant.now().plus(falta));
        return a;
    }

    @Test
    @DisplayName("Pix perto do fim recebe um aviso e fica marcado; cartao renovando nao recebe")
    void avisaSoQuemNaoRenovaSozinho() {
        Assinatura pix = assinatura(1, StatusAssinatura.ATIVA, null, Duration.ofDays(2));
        Assinatura cartao = assinatura(2, StatusAssinatura.ATIVA, "sub_1", Duration.ofDays(2));
        when(assinaturas.findByStatusInAndPeriodoFimBetweenAndAvisoRenovacaoEmIsNull(any(), any(), any()))
                .thenReturn(List.of(pix, cartao));
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(List.of(pix, cartao));

        int enviados = service.avisarAcessosTerminando();

        assertThat(enviados).isEqualTo(1);
        assertThat(pix.getAvisoRenovacaoEm()).isNotNull();
        assertThat(cartao.getAvisoRenovacaoEm()).isNull();
        verify(email).avisoCobranca(eq("aluno@qb.test"), eq("Aluno"), contains("termina"), anyString());
    }

    @Test
    @DisplayName("quem ja' renovou (outra assinatura vale ate depois) nao e' avisado")
    void naoAvisaQuemJaRenovou() {
        Assinatura antiga = assinatura(1, StatusAssinatura.ATIVA, null, Duration.ofDays(2));
        Assinatura renovada = assinatura(2, StatusAssinatura.ATIVA, null, Duration.ofDays(32));
        when(assinaturas.findByStatusInAndPeriodoFimBetweenAndAvisoRenovacaoEmIsNull(any(), any(), any()))
                .thenReturn(List.of(antiga));
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(List.of(renovada, antiga));

        assertThat(service.avisarAcessosTerminando()).isZero();
        verify(email, never()).avisoCobranca(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("falha de SMTP no aviso do webhook so' vai para o log")
    void falhaDeSmtpNaoPropaga() {
        doThrow(new AuthException(HttpStatus.SERVICE_UNAVAILABLE, "smtp fora"))
                .when(email).avisoCobranca(anyString(), anyString(), anyString(), anyString());

        service.aoAvisar(new AvisoCobranca(7L, AvisoCobranca.Tipo.PAGAMENTO_CONFIRMADO, "Básico",
                Instant.now()));

        verify(email).avisoCobranca(eq("aluno@qb.test"), eq("Aluno"), contains("Pagamento confirmado"), anyString());
    }
}
