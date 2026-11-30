package com.concurso.service;

import com.concurso.domain.Assinatura;
import com.concurso.domain.StatusAssinatura;
import com.concurso.integration.payment.PaymentGateway;
import com.concurso.domain.Usuario;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Direito ao esquecimento (LGPD): apaga a conta e todos os dados pessoais do usuário.
 *
 * <p>Os endpoints {@code DELETE /api/conta} e {@code POST /api/usuario/excluir} usam este serviço
 * (depois de confirmar a identidade no {@link AuthService}) para remover, de forma completa, perfil, assinaturas (e seus certames), tentativas, sessões, sessões de estudo,
 * identidades externas, contador de uso do Tutor, trilha de auditoria, eventos de pagamento e
 * tokens de conta (verificação/reset/alteração de e-mail).</p>
 *
 * <p>A ordem importa no PostgreSQL: {@code assinatura_certames} referencia {@code assinaturas(id)}
 * com {@code ON DELETE CASCADE}, mas a remoção é explícita aqui para também valer no H2 (usado nos
 * testes, sem a constraint de FK) e para não depender do banco.</p>
 *
 * <p><b>Cobrança recorrente:</b> antes de apagar qualquer coisa, a renovação das assinaturas
 * ativas é cancelada no gateway. Se o gateway não confirmar, nada é apagado (502): depois da
 * exclusão não sobraria conta nem assinatura para cancelar, e o cartão seguiria sendo cobrado.</p>
 *
 * <p>O cache do Tutor ({@code tutor_cache}) <b>não</b> é removido: ele é global e chaveado pelo
 * conteúdo (SHA-256 de {@code {contexto, mensagens}}), sem {@code usuario_id} nem dado pessoal —
 * apagá-lo destruiria o cache compartilhado de outros alunos sem apagar PII nenhuma.</p>
 */
@Service
public class ExclusaoContaService {

    private static final Logger log = LoggerFactory.getLogger(ExclusaoContaService.class);

    private final UsuarioRepository usuarios;
    private final AssinaturaRepository assinaturas;
    private final AssinaturaCertameRepository certames;
    private final EventoPagamentoRepository eventos;
    private final AcessoAuditoriaRepository auditorias;
    private final TutorUsoRepository tutorUso;
    private final SessaoRepository sessoes;
    private final TokenContaRepository tokens;
    private final AttemptRepository attempts;
    private final SessaoEstudoRepository estudos;
    private final IdentidadeExternaRepository identidades;
    private final PaymentGateway gateway;

    public ExclusaoContaService(UsuarioRepository usuarios, AssinaturaRepository assinaturas,
                                AssinaturaCertameRepository certames, EventoPagamentoRepository eventos,
                                AcessoAuditoriaRepository auditorias, TutorUsoRepository tutorUso,
                                SessaoRepository sessoes, TokenContaRepository tokens,
                                AttemptRepository attempts, SessaoEstudoRepository estudos,
                                IdentidadeExternaRepository identidades, PaymentGateway gateway) {
        this.usuarios = usuarios;
        this.assinaturas = assinaturas;
        this.certames = certames;
        this.eventos = eventos;
        this.auditorias = auditorias;
        this.tutorUso = tutorUso;
        this.sessoes = sessoes;
        this.tokens = tokens;
        this.attempts = attempts;
        this.estudos = estudos;
        this.identidades = identidades;
        this.gateway = gateway;
    }

    /**
     * Apaga a conta e todos os seus dados. Não confere identidade: quem chama
     * ({@link AuthService#confirmarIdentidade}) já exigiu senha ou credencial do Google.
     */
    @Transactional
    public void excluir(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado."));

        List<Assinatura> doUsuario = assinaturas.findByUsuarioIdOrderByCriadaEmDesc(usuarioId);
        encerrarCobrancas(doUsuario);

        // Assinaturas e seus certames (cascata explícita, antes de apagar a assinatura).
        for (Assinatura assinatura : doUsuario) {
            certames.deleteByAssinaturaId(assinatura.getId());
        }
        assinaturas.deleteByUsuarioId(usuarioId);

        // Demais registros pessoais, em qualquer ordem (sem FK entre si e o usuário).
        eventos.deleteByUsuarioId(usuarioId);
        auditorias.deleteByUsuarioId(usuarioId);
        tutorUso.deleteByUsuarioId(usuarioId);
        sessoes.deleteByUsuarioId(usuarioId);
        tokens.deleteByUsuarioId(usuarioId);
        attempts.deleteByUsuarioId(usuarioId);
        estudos.deleteByUsuarioId(usuarioId);
        identidades.deleteByUsuarioId(usuarioId);

        usuarios.delete(usuario);
    }

    /** Cancela no gateway toda assinatura que ainda pode gerar cobrança. Falhou → aborta tudo. */
    private void encerrarCobrancas(List<Assinatura> doUsuario) {
        for (Assinatura assinatura : doUsuario) {
            String idGateway = assinatura.getGatewaySubscriptionId();
            if (idGateway == null || idGateway.isBlank()) {
                continue;
            }
            StatusAssinatura status = assinatura.getStatus();
            if (status != StatusAssinatura.ATIVA && status != StatusAssinatura.EM_ATRASO) {
                continue;
            }
            try {
                gateway.cancelarAssinaturaOuFalhar(idGateway);
            } catch (RuntimeException e) {
                log.warn("Exclusao da conta do usuario {} abortada: gateway nao cancelou a assinatura {}: {}",
                        assinatura.getUsuarioId(), idGateway, e.getMessage());
                throw new AuthException(HttpStatus.BAD_GATEWAY,
                        "Não conseguimos cancelar a cobrança recorrente da sua assinatura agora, então "
                                + "nada foi apagado. Tente de novo em alguns minutos.");
            }
        }
    }
}
