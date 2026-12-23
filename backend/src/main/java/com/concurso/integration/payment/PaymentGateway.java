package com.concurso.integration.payment;

import java.time.Instant;

/**
 * Contrato de gateway de pagamento. A ideia é permitir trocar de provedor (PagBank, Pagar.me,
 * Stripe) sem tocar no serviço de assinatura.
 *
 * <p>Não existe dado de cartão na aplicação: o aluno paga na página hospedada do gateway e nós
 * só recebemos o resultado por webhook.</p>
 */
public interface PaymentGateway {

    /** Identificador curto gravado no banco ({@code pagbank}). */
    String id();

    /** Credenciais presentes? Sem isso o checkout responde erro amigável. */
    boolean configurado();

    CheckoutCriado criarCheckout(DadosCheckout dados);

    /**
     * Cancela a renovação no gateway. O acesso local continua até o fim do período pago.
     * Sem recorrência (Pix) não faz nada; se o gateway não confirmar, <b>lança</b> — senão o aluno
     * acharia que cancelou e o cartão seguiria sendo cobrado.
     */
    void cancelarAssinatura(RecorrenciaGateway recorrencia);

    /**
     * @param assinaturaId id da assinatura no gateway; vazio se o webhook com ele ainda não chegou
     * @param planoId      id do plano criado junto com o checkout; vazio no Pix
     * @param criadaEm     quando o checkout foi criado (delimita a busca pelo plano)
     */
    record RecorrenciaGateway(String assinaturaId, String planoId, Instant criadaEm) {
    }

    /** Dados de autenticacao que chegam no webhook (token, assinatura e headers). */
    record WebhookRequest(String token, String signature, String requestId, String body) {
    }

    /** Confere o token que o gateway manda no header do webhook. */
    boolean webhookValido(String tokenRecebido);

    /**
     * Validacao completa do webhook. O padrao mantem o token; gateways com assinatura
     * criptografica (HMAC) sobrescrevem para validar a assinatura.
     */
    default boolean webhookValido(WebhookRequest request) {
        return webhookValido(request.token());
    }

    /** Traduz o corpo do webhook para o nosso vocabulário. */
    EventoWebhook traduzir(String corpoBruto);

    record DadosCliente(
            String nome,
            String email,
            String cpfCnpj,
            String telefone
    ) {
    }

    record DadosCheckout(
            DadosCliente cliente,
            String codigoPlano,
            String nomePlano,
            int valorCentavos,
            String ciclo,
            String referenciaExterna,
            String urlSucesso,
            String urlCancelamento,
            /** "CARTAO" (renovação automática) ou "PIX" (cobrança avulsa). */
            String metodo
    ) {
    }

    /** @param planoId id do plano de recorrência aberto no gateway; vazio no pagamento avulso */
    record CheckoutCriado(String id, String url, String planoId) {
    }

    /**
     * @param id            id do evento no gateway (chave de idempotência)
     * @param tipo          tipo bruto do evento (ex.: {@code PAYMENT_RECEIVED})
     * @param assinaturaId  id da assinatura no gateway, quando houver
     * @param checkoutId    id do checkout no gateway, quando houver
     * @param referenciaExterna  valor que enviamos no checkout, para casar com o usuário
     * @param vencimento    vencimento da cobrança, quando houver
     * @param pago          true quando o evento representa pagamento confirmado
     * @param valorCentavos valor efetivamente pago, em centavos; {@code -1} quando o gateway
     *                      não informa (a validação de valor é então ignorada)
     * @param moeda         moeda do pagamento (ex.: {@code BRL}); vazio quando desconhecida
     * @param planoId       id do plano de recorrência no gateway, quando houver
     */
    record EventoWebhook(
            String id,
            String tipo,
            String assinaturaId,
            String checkoutId,
            String referenciaExterna,
            Instant vencimento,
            boolean pago,
            long valorCentavos,
            String moeda,
            String planoId
    ) {
        /** Evento sem plano de recorrência. */
        public EventoWebhook(String id, String tipo, String assinaturaId, String checkoutId,
                             String referenciaExterna, Instant vencimento, boolean pago,
                             long valorCentavos, String moeda) {
            this(id, tipo, assinaturaId, checkoutId, referenciaExterna, vencimento, pago,
                    valorCentavos, moeda, "");
        }

        /** Compatibilidade para eventos sem informação de valor. */
        public EventoWebhook(String id, String tipo, String assinaturaId, String checkoutId,
                             String referenciaExterna, Instant vencimento, boolean pago) {
            this(id, tipo, assinaturaId, checkoutId, referenciaExterna, vencimento, pago, -1L, "");
        }
    }
}
