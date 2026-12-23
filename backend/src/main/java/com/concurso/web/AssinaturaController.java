package com.concurso.web;

import com.concurso.domain.Assinatura;
import com.concurso.domain.Plano;
import com.concurso.domain.StatusAssinatura;
import com.concurso.domain.Usuario;
import com.concurso.integration.payment.PaymentGateway;
import com.concurso.repo.PlanoRepository;
import com.concurso.repo.UsuarioRepository;
import com.concurso.service.AcessoService;
import com.concurso.service.RateLimiter;
import com.concurso.service.AssinaturaService;
import com.concurso.service.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Planos, assinatura do aluno e webhook do gateway. */
@RestController
@RequestMapping("/api")
public class AssinaturaController {

    private final AssinaturaService assinaturas;
    private final AcessoService acesso;
    private final PlanoRepository planos;
    private final UsuarioRepository usuarios;
    private final RateLimiter limiter;

    public AssinaturaController(AssinaturaService assinaturas, AcessoService acesso,
                                PlanoRepository planos, UsuarioRepository usuarios,
                                RateLimiter limiter) {
        this.assinaturas = assinaturas;
        this.acesso = acesso;
        this.planos = planos;
        this.usuarios = usuarios;
        this.limiter = limiter;
    }

    /** Catálogo público de planos. */
    @GetMapping("/planos")
    public List<DtosAssinatura.PlanoView> planos() {
        return DtosAssinatura.planos(planos.findByAtivoTrueOrderByValorCentavosAsc());
    }

    /** Plano efetivo do aluno + uso do dia (alimenta a barra de limite do FREE e o painel). */
    @GetMapping("/assinatura")
    public DtosAssinatura.AssinaturaView minha(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        Assinatura atual = assinaturas.assinaturaAtual(usuarioId).orElse(null);
        Plano plano = acesso.planoDe(usuarioId);
        // Checkout PENDENTE ainda nao libera conteudo, mas a escolha ja pode ser exibida no painel.
        List<String> certames = atual != null && atual.getStatus() == StatusAssinatura.PENDENTE
                ? acesso.certamesDaAssinatura(atual.getId()).stream().sorted().toList()
                : acesso.certamesDe(usuarioId).stream().sorted().toList();
        return new DtosAssinatura.AssinaturaView(
                atual == null ? "SEM_ASSINATURA" : atual.getStatus().name(),
                DtosAssinatura.view(plano),
                atual == null ? null : atual.getPeriodoFim(),
                atual != null && atual.isCancelaNoFim(),
                atual == null ? null : atual.getCarenciaFim(),
                atual != null && atual.liberaPro(),
                assinaturas.pagamentoConfigurado(),
                certames,
                plano.isTutorIa(),
                DtosAssinatura.tutorUso(plano, acesso.usadoTutorHoje(usuarioId)),
                acesso.podeTrocarCertame(usuarioId));
    }

    @GetMapping("/assinatura/uso")
    public DtosAssinatura.PlanoAtualView uso(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        Plano plano = acesso.planoDe(usuarioId);
        return new DtosAssinatura.PlanoAtualView(
                DtosAssinatura.view(plano),
                plano.getLimiteDiarioQuestoes(),
                plano.ilimitado(),
                acesso.respondidasHoje(usuarioId));
    }

    /** Cria a sessão de checkout hospedado e devolve a URL de pagamento. */
    @PostMapping("/assinatura/checkout")
    public DtosAssinatura.CheckoutView checkout(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
            @Valid @RequestBody DtosAssinatura.CheckoutRequest request) {
        limiter.exigir("checkout:" + usuarioId, 5);
        Plano plano = planos.findByCodigo(request.plano())
                .orElseThrow(() -> new IllegalArgumentException("Plano inexistente."));
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new IllegalStateException("Usuario nao encontrado."));

        String nomeCobranca = nomeCompleto(request.nome() != null && !request.nome().isBlank()
                ? request.nome() : usuario.getNome());
        String url = assinaturas.iniciarCheckout(usuarioId, plano.getId(), request.certames(),
                new PaymentGateway.DadosCliente(
                        nomeCobranca,
                        usuario.getEmail(),
                        request.cpfCnpj(),
                        request.telefone()),
                request.metodo());
        return new DtosAssinatura.CheckoutView(url);
    }

    /**
     * O PagBank exige nome e sobrenome do titular.
     * Valida antes de chamar o gateway, com uma mensagem que o aluno entende.
     */
    static String nomeCompleto(String nome) {
        String limpo = nome == null ? "" : nome.strip().replaceAll("\\s+", " ");
        String[] partes = limpo.split(" ");
        boolean ok = partes.length >= 2 && limpo.length() <= 100;
        for (String parte : partes) {
            ok = ok && parte.codePoints().filter(Character::isLetter).count() >= 2;
        }
        if (!ok || !limpo.codePoints().allMatch(c -> Character.isLetter(c) || c == ' ' || c == '\'' || c == '-' || c == '.')) {
            throw new IllegalArgumentException("Informe o nome completo (nome e sobrenome), como está no CPF.");
        }
        return limpo;
    }

    /**
     * Troca os certames contratados. Uma troca por ciclo (auditada); a regra de quantidade
     * (exatamente 1 no Básico, 1..3 no Plus) é validada no servidor.
     */
    @PutMapping("/assinatura/certames")
    public Map<String, Object> trocarCertames(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
            @Valid @RequestBody DtosAssinatura.CertamesRequest request,
            HttpServletRequest requisicao) {
        limiter.exigir("troca-certames:" + usuarioId, 5);
        List<String> novos = acesso.trocarCertames(usuarioId, request.certames(),
                ClienteIp.de(requisicao));
        return Map.of("ok", true, "certames", novos);
    }

    /** Cancela a renovação; o acesso continua até o fim do período já pago. */
    @PostMapping("/assinatura/cancelar")
    public Map<String, Object> cancelar(
            @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        assinaturas.cancelar(usuarioId);
        return Map.of("ok", true);
    }

    /**
     * Webhook do gateway. Rota pública (não tem sessão de aluno), protegida pela
     * assinatura que o PagBank calcula sobre o corpo. O corpo entra em bytes: a assinatura só confere
     * com o conteúdo exato que chegou.
     */
    @PostMapping("/webhooks/pagbank")
    public Map<String, Object> webhook(@RequestBody byte[] corpo, HttpServletRequest requisicao) {
        PaymentGateway.WebhookRequest webhook = new PaymentGateway.WebhookRequest(
                requisicao.getHeader("x-authenticity-token"),
                String.join(",", Collections.list(requisicao.getHeaders("x-payload-signature"))),
                null,
                new String(corpo, StandardCharsets.UTF_8));
        // Autentica antes de contar no limitador: trafego anonimo nao consome o balde.
        if (!assinaturas.webhookValido(webhook)) {
            throw new AuthException(org.springframework.http.HttpStatus.UNAUTHORIZED,
                    "Assinatura do webhook invalida.");
        }
        limiter.exigir("webhook-pagbank:" + ClienteIp.de(requisicao), 600);
        AssinaturaService.ResultadoWebhook resultado = assinaturas.processarWebhook(webhook);
        return Map.of("ok", true, "resultado", resultado.name());
    }
}
