package com.concurso.service;

import com.concurso.integration.payment.PaymentGateway;
import com.concurso.repo.QuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Diagnóstico de prontidão da aplicação, sem expor segredo nenhum.
 *
 * <p>Nasceu de um problema real: o deploy gravou `ASAAS_API_KEY` vazia e o site subiu
 * "funcionando", só que sem checkout e com o webhook recusando tudo. Um resumo no boot e um
 * endpoint público de status teriam mostrado isso em segundos.</p>
 *
 * <p>O que sai daqui é apenas booleano/contagem/rótulo — nunca chave, senha ou token.</p>
 */
@Service
@Order(0)
public class DiagnosticoService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DiagnosticoService.class);

    private final QuestionRepository questoes;
    private final EmailService email;
    private final PaymentGateway gateway;

    @Value("${concurso.asaas.api-key:}")
    private String chaveConfigurada;

    @Value("${concurso.asaas.base-url:}")
    private String urlBasePagamento;

    @Value("${concurso.asaas.webhook-token:}")
    private String tokenWebhook;

    @Value("${concurso.google.client-id:}")
    private String googleClientId;

    @Value("${concurso.app.url:}")
    private String urlApp;

    @Value("${concurso.seo.url:}")
    private String urlSeo;

    public DiagnosticoService(QuestionRepository questoes, EmailService email, PaymentGateway gateway) {
        this.questoes = questoes;
        this.email = email;
        this.gateway = gateway;
    }

    public record Estado(
            boolean bancoOk,
            long questoes,
            boolean emailConfigurado,
            boolean pagamentoConfigurado,
            String gateway,
            String ambientePagamento,
            boolean chavePagamentoPresente,
            boolean tokenWebhookPresente,
            boolean loginGoogleConfigurado,
            String urlApp,
            String urlSeo,
            String alerta
    ) {
    }

    public Estado estado() {
        long total = -1;
        boolean bancoOk = false;
        try {
            total = questoes.count();
            bancoOk = true;
        } catch (RuntimeException e) {
            log.warn("Diagnostico: banco indisponivel: {}", e.getMessage());
        }

        boolean pagamento = gateway != null && gateway.configurado();
        return new Estado(
                bancoOk,
                total,
                email != null && email.configurado(),
                pagamento,
                gateway == null ? "nenhum" : gateway.id(),
                ambiente(),
                !chaveConfigurada.isBlank(),
                !tokenWebhook.isBlank(),
                !googleClientId.isBlank(),
                urlApp == null ? "" : urlApp,
                urlSeo == null ? "" : urlSeo,
                alerta(pagamento));
    }

    /** "sandbox", "producao" ou "indefinido", deduzido da URL base do gateway. */
    private String ambiente() {
        String url = urlBasePagamento == null ? "" : urlBasePagamento.toLowerCase();
        if (url.isBlank()) {
            return "indefinido";
        }
        return url.contains("sandbox") ? "sandbox" : "producao";
    }

    /**
     * Alertas de configuração incoerente. A chave do Asaas de homologação tem "hmlg" no valor;
     * usá-la contra a base de produção (ou o contrário) devolve `invalid_environment` em toda
     * chamada, então vale avisar no boot em vez de descobrir no checkout.
     */
    private String alerta(boolean pagamento) {
        String ambiente = ambiente();
        boolean chaveHmlg = chaveConfigurada != null && chaveConfigurada.contains("hmlg");
        if (!pagamento) {
            return "Pagamento desabilitado: ASAAS_API_KEY vazia (o botao de assinatura fica inativo).";
        }
        if (chaveHmlg && "producao".equals(ambiente)) {
            return "Chave do Asaas parece de sandbox, mas ASAAS_BASE_URL aponta para producao.";
        }
        if (!chaveHmlg && "sandbox".equals(ambiente)) {
            return "Chave do Asaas nao parece de sandbox, mas ASAAS_BASE_URL aponta para sandbox.";
        }
        if (tokenWebhook == null || tokenWebhook.isBlank()) {
            return "ASAAS_WEBHOOK_TOKEN vazio: o webhook responde 401 e o pagamento nao libera acesso.";
        }
        if (email == null || !email.configurado()) {
            return "SMTP incompleto: contas novas nascem verificadas (envio de e-mail pausado).";
        }
        return "";
    }

    /** Versão segura para JSON (o endpoint público devolve isto). */
    public Map<String, Object> resumoJson() {
        Estado e = estado();
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("ok", e.bancoOk());
        json.put("questoes", e.questoes());
        json.put("emailConfigurado", e.emailConfigurado());
        json.put("pagamentoConfigurado", e.pagamentoConfigurado());
        json.put("gateway", e.gateway());
        json.put("ambientePagamento", e.ambientePagamento());
        json.put("chavePagamentoPresente", e.chavePagamentoPresente());
        json.put("tokenWebhookPresente", e.tokenWebhookPresente());
        json.put("loginGoogleConfigurado", e.loginGoogleConfigurado());
        json.put("urlApp", e.urlApp());
        json.put("urlSeo", e.urlSeo());
        if (!e.alerta().isBlank()) {
            json.put("alerta", e.alerta());
        }
        return json;
    }

    /** Uma linha no log de boot, para o deploy mostrar na hora o que está faltando. */
    @Override
    public void run(ApplicationArguments args) {
        Estado e = estado();
        log.info("DIAGNOSTICO banco={}({}) email={} pagamento={}({}) webhookToken={} google={} appUrl={}",
                e.bancoOk() ? "ok" : "falha",
                e.questoes(),
                e.emailConfigurado() ? "configurado" : "inativo",
                e.pagamentoConfigurado() ? "configurado" : "inativo",
                e.ambientePagamento(),
                e.tokenWebhookPresente() ? "sim" : "nao",
                e.loginGoogleConfigurado() ? "sim" : "nao",
                e.urlApp().isBlank() ? "(vazio)" : e.urlApp());
        if (!e.alerta().isBlank()) {
            log.warn("DIAGNOSTICO atencao: {}", e.alerta());
        }
    }
}
