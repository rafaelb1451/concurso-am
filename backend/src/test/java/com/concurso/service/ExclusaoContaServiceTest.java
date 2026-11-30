package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.integration.payment.PaymentGateway;
import com.concurso.repo.AcessoAuditoriaRepository;
import com.concurso.repo.AssinaturaCertameRepository;
import com.concurso.repo.AssinaturaRepository;
import com.concurso.repo.AttemptRepository;
import com.concurso.repo.EventoPagamentoRepository;
import com.concurso.repo.IdentidadeExternaRepository;
import com.concurso.repo.SessaoEstudoRepository;
import com.concurso.repo.SessaoRepository;
import com.concurso.repo.TokenContaRepository;
import com.concurso.repo.TutorUsoRepository;
import com.concurso.repo.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Excluir a conta de quem paga por cartão precisa encerrar a cobrança recorrente no gateway:
 * depois da exclusão não sobra ninguém para cancelá-la.
 */
@ExtendWith(MockitoExtension.class)
class ExclusaoContaServiceTest {

    @Mock private UsuarioRepository usuarios;
    @Mock private AssinaturaRepository assinaturas;
    @Mock private AssinaturaCertameRepository certames;
    @Mock private EventoPagamentoRepository eventos;
    @Mock private AcessoAuditoriaRepository auditorias;
    @Mock private TutorUsoRepository tutorUso;
    @Mock private SessaoRepository sessoes;
    @Mock private TokenContaRepository tokens;
    @Mock private AttemptRepository attempts;
    @Mock private SessaoEstudoRepository estudos;
    @Mock private IdentidadeExternaRepository identidades;
    @Mock private PaymentGateway gateway;

    private ExclusaoContaService service;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        service = new ExclusaoContaService(usuarios, assinaturas, certames, eventos, auditorias,
                tutorUso, sessoes, tokens, attempts, estudos, identidades, gateway);
        usuario = new Usuario();
        usuario.setId(7L);
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
    }

    private static Assinatura assinatura(long id, StatusAssinatura status, String idGateway) {
        Assinatura a = new Assinatura();
        a.setUsuarioId(7L);
        a.setStatus(status);
        a.setGatewaySubscriptionId(idGateway);
        return a;
    }

    @Test
    @DisplayName("cancela no gateway as assinaturas que ainda cobram e depois apaga tudo")
    void cancelaCobrancaAntesDeApagar() {
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(List.of(
                assinatura(1, StatusAssinatura.ATIVA, "sub_ativa"),
                assinatura(2, StatusAssinatura.EM_ATRASO, "sub_atraso"),
                assinatura(3, StatusAssinatura.CANCELADA, "sub_ja_cancelada"),
                assinatura(4, StatusAssinatura.ATIVA, null))); // Pix avulso: nada recorrente

        service.excluir(7L);

        verify(gateway).cancelarAssinaturaOuFalhar("sub_ativa");
        verify(gateway).cancelarAssinaturaOuFalhar("sub_atraso");
        verify(gateway, never()).cancelarAssinaturaOuFalhar("sub_ja_cancelada");
        verify(usuarios).delete(usuario);
        verify(identidades).deleteByUsuarioId(7L);
        verify(sessoes).deleteByUsuarioId(7L);
    }

    @Test
    @DisplayName("se o gateway nao confirma o cancelamento, nada e' apagado (502)")
    void gatewayFalhouNadaEApagado() {
        when(assinaturas.findByUsuarioIdOrderByCriadaEmDesc(7L)).thenReturn(List.of(
                assinatura(1, StatusAssinatura.ATIVA, "sub_ativa")));
        doThrow(new IllegalStateException("fora do ar")).when(gateway).cancelarAssinaturaOuFalhar("sub_ativa");

        assertThatThrownBy(() -> service.excluir(7L))
                .isInstanceOf(AuthException.class)
                .extracting(e -> ((AuthException) e).getStatus())
                .isEqualTo(HttpStatus.BAD_GATEWAY);

        verify(usuarios, never()).delete(any());
        verify(assinaturas, never()).deleteByUsuarioId(anyLong());
        verify(attempts, never()).deleteByUsuarioId(anyLong());
    }
}
