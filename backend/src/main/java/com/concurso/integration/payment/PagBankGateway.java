package com.concurso.integration.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Implementação do PagBank: checkout hospedado, webhook e cancelamento de recorrência.
 *
 * <p>São duas APIs com o mesmo token: a de Checkout ({@code api.pagseguro.com}) cria a página de
 * pagamento; a de Pagamentos Recorrentes ({@code api.assinaturas.pagseguro.com}) guarda a assinatura
 * que o PagBank abre sozinho no primeiro pagamento com cartão. O checkout devolve só o id do plano
 * ({@code PLAN_}); o id da assinatura ({@code SUBS_}) chega depois, pelo webhook. Por isso cada
 * checkout cria um plano próprio, e o plano é o elo entre os dois. Ver
 * {@code docs/integracao-pagbank.md}.</p>
 */
@Component
public class PagBankGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(PagBankGateway.class);
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    /** Limite do PagBank para cada URL de notificação. */
    private static final int MAX_URL_NOTIFICACAO = 100;
    /** Intervalo mínimo entre buscas da chave pública: tráfego falso não pode virar chamada externa. */
    private static final Duration INTERVALO_CHAVE = Duration.ofMinutes(10);

    private final String tokenFixo;
    private final String arquivoToken;
    private final String baseUrl;
    private final String assinaturasUrl;
    private final String urlApp;
    private final ObjectMapper mapper;
    private final HttpClient http;

    private volatile String chavePublica = "";
    private Instant ultimaBuscaChave = Instant.EPOCH;

    @Autowired
    public PagBankGateway(
            @Value("${concurso.pagbank.token:}") String tokenFixo,
            @Value("${concurso.pagbank.token-arquivo:}") String arquivoToken,
            @Value("${concurso.pagbank.base-url:https://sandbox.api.pagseguro.com}") String baseUrl,
            @Value("${concurso.pagbank.assinaturas-base-url:}") String assinaturasUrl,
            @Value("${concurso.app.url:http://localhost:5173}") String urlApp,
            ObjectMapper mapper) {
        this.tokenFixo = limpo(tokenFixo);
        this.arquivoToken = limpo(arquivoToken);
        this.baseUrl = semBarra(limpo(baseUrl));
        // Sem valor explícito, acompanha o ambiente da API principal: não há como misturar os dois.
        this.assinaturasUrl = !limpo(assinaturasUrl).isEmpty() ? semBarra(limpo(assinaturasUrl))
                : this.baseUrl.contains("sandbox") ? "https://sandbox.api.assinaturas.pagseguro.com"
                : "https://api.assinaturas.pagseguro.com";
        this.urlApp = semBarra(limpo(urlApp));
        this.mapper = mapper;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    }

    @Override
    public String id() {
        return "pagbank";
    }

    @Override
    public boolean configurado() {
        return !token().isEmpty();
    }

    private String token() {
        if (!tokenFixo.isEmpty()) {
            return tokenFixo;
        }
        if (!arquivoToken.isEmpty() && Files.exists(Path.of(arquivoToken))) {
            try {
                return Files.readString(Path.of(arquivoToken), StandardCharsets.UTF_8).trim();
            } catch (IOException e) {
                log.warn("Nao consegui ler o token do PagBank em {}", arquivoToken);
            }
        }
        return "";
    }

    // ---------------------------------------------------------------- checkout

    @Override
    public CheckoutCriado criarCheckout(DadosCheckout dados) {
        if (!configurado()) {
            throw new IllegalStateException("Pagamento nao configurado no servidor.");
        }
        JsonNode resposta = chamar("POST", baseUrl + "/checkouts", montarCheckout(dados));
        String id = texto(resposta, "id");
        String url = "";
        for (JsonNode link : resposta.path("links")) {
            if ("PAY".equalsIgnoreCase(texto(link, "rel"))) {
                url = texto(link, "href");
            }
        }
        if (id.isBlank() || url.isBlank()) {
            throw new IllegalStateException("O PagBank nao devolveu o link do checkout.");
        }
        String plano = texto(resposta.path("recurrence_plan"), "id");
        if (!pix(dados) && plano.isBlank()) {
            // sem o plano nao da' para achar a assinatura depois (renovar e cancelar)
            log.error("Checkout {} recorrente voltou sem recurrence_plan.id.", id);
            throw new IllegalStateException("O PagBank nao devolveu o plano da recorrencia.");
        }
        return new CheckoutCriado(id, url, plano);
    }

    Map<String, Object> montarCheckout(DadosCheckout dados) {
        DadosCliente c = dados.cliente();
        Map<String, Object> cliente = new LinkedHashMap<>();
        cliente.put("name", c.nome());
        String email = limpo(c.email());
        if (email.length() >= 10 && email.length() <= 60) {
            cliente.put("email", email);
        }
        cliente.put("tax_id", c.cpfCnpj());
        String telefone = limpo(c.telefone());
        // O PagBank so' aceita celular (9 digitos comecando por 9). Fixo: o aluno informa na pagina deles.
        if (telefone.length() == 11 && telefone.charAt(2) == '9') {
            cliente.put("phone", Map.of("country", "+55",
                    "area", telefone.substring(0, 2), "number", telefone.substring(2)));
        }

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("reference_id", dados.codigoPlano());
        item.put("name", cortar("QB Concurso - " + dados.nomePlano(), 100));
        item.put("quantity", 1);
        item.put("unit_amount", dados.valorCentavos());

        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("reference_id", dados.referenciaExterna());
        corpo.put("expiration_date", OffsetDateTime.now(FUSO).plusDays(1).truncatedTo(ChronoUnit.SECONDS).toString());
        corpo.put("customer", cliente);
        corpo.put("items", List.of(item));

        if (pix(dados)) {
            corpo.put("payment_methods", List.of(Map.of("type", "PIX")));
        } else {
            corpo.put("payment_methods", List.of(Map.of("type", "CREDIT_CARD")));
            // parcelar mudaria o valor cobrado (juros) e nao faz sentido numa mensalidade
            corpo.put("payment_methods_configs", List.of(Map.of("type", "CREDIT_CARD",
                    "config_options", List.of(Map.of("option", "INSTALLMENTS_LIMIT", "value", "1")))));
            corpo.put("recurrence_plan", Map.of(
                    "name", cortar("QB " + dados.nomePlano() + " " + dados.referenciaExterna(), 100),
                    "interval", Map.of("unit", "ANUAL".equalsIgnoreCase(dados.ciclo()) ? "YEAR" : "MONTH",
                            "length", 1)));
        }

        // localhost nao serve nem para retorno nem para webhook
        if (limpo(dados.urlSucesso()).startsWith("https://")) {
            corpo.put("redirect_url", dados.urlSucesso());
            corpo.put("return_url", dados.urlCancelamento());
        }
        String webhook = urlApp + "/api/webhooks/pagbank";
        if (webhook.startsWith("https://") && webhook.length() <= MAX_URL_NOTIFICACAO) {
            corpo.put("notification_urls", List.of(webhook));
            corpo.put("payment_notification_urls", List.of(webhook));
        } else {
            log.warn("Checkout sem webhook: CONCURSO_APP_URL precisa ser https e curta. O pagamento nao liberara acesso.");
        }
        return corpo;
    }

    private static boolean pix(DadosCheckout dados) {
        return "PIX".equalsIgnoreCase(dados.metodo());
    }

    // ---------------------------------------------------------------- cancelamento

    @Override
    public void cancelarAssinatura(RecorrenciaGateway r) {
        String id = limpo(r.assinaturaId());
        if (id.isEmpty() && limpo(r.planoId()).isEmpty()) {
            return; // Pix: pagamento unico, nao ha' renovacao para cancelar
        }
        if (!configurado()) {
            throw new IllegalStateException("Pagamento nao configurado no servidor.");
        }
        if (id.isEmpty()) {
            id = acharAssinatura(r);
        }
        String recurso = assinaturasUrl + "/subscriptions/" + id;
        try {
            chamar("PUT", recurso + "/cancel", null);
        } catch (RuntimeException e) {
            // Ja' estava encerrada no PagBank? Entao nao ha' o que cancelar. Senao, o cartao continuaria
            // sendo cobrado: o erro sobe para ninguem achar que cancelou.
            String status = texto(chamar("GET", recurso, null), "status");
            if (!"CANCELED".equals(status) && !"EXPIRED".equals(status)) {
                throw e;
            }
        }
    }

    /** Webhook com o SUBS_ não chegou: procura a assinatura aberta pelo plano deste checkout. */
    private String acharAssinatura(RecorrenciaGateway r) {
        LocalDate dia = LocalDate.ofInstant(r.criadaEm(), FUSO);
        JsonNode lista = chamar("GET", assinaturasUrl + "/subscriptions?created_at_start=" + dia.minusDays(1)
                + "&created_at_end=" + dia.plusDays(3), null);
        String id = assinaturaDoPlano(lista, r.planoId());
        if (id.isEmpty()) {
            log.error("Nao achei no PagBank a assinatura do plano {}: cancele pelo painel de recorrencia.",
                    r.planoId());
            throw new IllegalStateException("Assinatura nao localizada no gateway.");
        }
        return id;
    }

    /** O formato da listagem não é documentado: aceita a lista na raiz ou dentro de qualquer campo. */
    static String assinaturaDoPlano(JsonNode no, String planoId) {
        if (no.isObject() && texto(no, "id").startsWith("SUBS_")) {
            return planoId.equals(texto(no.path("plan"), "id")) ? texto(no, "id") : "";
        }
        for (JsonNode filho : no) {
            String achado = filho.isContainer() ? assinaturaDoPlano(filho, planoId) : "";
            if (!achado.isEmpty()) {
                return achado;
            }
        }
        return "";
    }

    // ---------------------------------------------------------------- webhook

    /** A assinatura do PagBank cobre o corpo; só o token do cabeçalho não prova nada. */
    @Override
    public boolean webhookValido(String tokenRecebido) {
        return false;
    }

    /**
     * Aceita os dois modelos que o PagBank usa hoje: {@code x-authenticity-token}
     * (SHA-256 de {@code token-corpo}) e {@code x-payload-signature} (ECDSA com chave pública).
     */
    @Override
    public boolean webhookValido(WebhookRequest request) {
        String token = token();
        if (token.isEmpty() || request.body() == null) {
            return false; // fail closed
        }
        String recebido = limpo(request.token()).toLowerCase(Locale.ROOT);
        if (!recebido.isEmpty() && MessageDigest.isEqual(
                sha256(token + "-" + request.body()).getBytes(StandardCharsets.UTF_8),
                recebido.getBytes(StandardCharsets.UTF_8))) {
            return true;
        }
        String assinaturas = limpo(request.signature());
        if (assinaturas.isEmpty()) {
            return false;
        }
        return assinaturaConfere(chavePublica, assinaturas, request.body())
                || (renovarChavePublica() && assinaturaConfere(chavePublica, assinaturas, request.body()));
    }

    static String sha256(String valor) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** O cabeçalho pode trazer mais de uma assinatura durante a troca de chaves; basta uma valer. */
    static boolean assinaturaConfere(String chaveBase64, String assinaturas, String corpo) {
        if (chaveBase64.isEmpty()) {
            return false;
        }
        for (String valor : assinaturas.replaceAll("[\\[\\]\\s]", "").split(",")) {
            try {
                PublicKey chave = KeyFactory.getInstance("EC").generatePublic(
                        new X509EncodedKeySpec(Base64.getDecoder().decode(chaveBase64)));
                Signature verificador = Signature.getInstance("SHA256withECDSA");
                verificador.initVerify(chave);
                verificador.update(corpo.getBytes(StandardCharsets.UTF_8));
                if (verificador.verify(Base64.getDecoder().decode(valor))) {
                    return true;
                }
            } catch (java.security.GeneralSecurityException | IllegalArgumentException e) {
                // valor malformado: tenta o proximo
            }
        }
        return false;
    }

    private synchronized boolean renovarChavePublica() {
        if (Instant.now().isBefore(ultimaBuscaChave.plus(INTERVALO_CHAVE))) {
            return !chavePublica.isEmpty();
        }
        ultimaBuscaChave = Instant.now();
        try {
            String nova = texto(chamar("GET", baseUrl + "/public-keys?type=webhook", null), "public_key");
            if (!nova.isBlank()) {
                chavePublica = nova;
            }
        } catch (RuntimeException e) {
            log.warn("Nao consegui buscar a chave publica de webhook do PagBank.");
        }
        return !chavePublica.isEmpty();
    }

    @Override
    public EventoWebhook traduzir(String corpoBruto) {
        try {
            JsonNode raiz = mapper.readTree(corpoBruto);
            if (!texto(raiz, "event").isEmpty()) {
                return traduzirAssinatura(raiz);
            }
            String id = texto(raiz, "id");
            if (id.startsWith("CHEC_")) {
                // Expirar ou inativar o link nao muda acesso: ele pode ter sido pago antes disso.
                String status = texto(raiz, "status");
                return new EventoWebhook(id + ":" + status, "CHECKOUT_" + status, "", id,
                        texto(raiz, "reference_id"), null, false);
            }
            if (id.startsWith("ORDE_")) {
                return traduzirPedido(raiz);
            }
            if (id.startsWith("CHAR_")) {
                return traduzirCobranca(raiz, texto(raiz, "reference_id"));
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Webhook do PagBank em formato inesperado.");
        }
        throw new IllegalArgumentException("Webhook do PagBank em formato inesperado.");
    }

    /** Pagamento do checkout (Pix ou 1ª cobrança do cartão). */
    private static EventoWebhook traduzirPedido(JsonNode pedido) {
        JsonNode cobranca = null;
        for (JsonNode c : pedido.path("charges")) {
            cobranca = c;
            if ("PAID".equals(texto(c, "status"))) {
                break; // o aluno pode ter errado um cartao antes de acertar
            }
        }
        String referencia = texto(pedido, "reference_id");
        if (cobranca == null) {
            return new EventoWebhook(texto(pedido, "id") + ":SEM_COBRANCA", "PAYMENT_CREATED", "", "",
                    referencia, null, false);
        }
        return traduzirCobranca(cobranca, referencia);
    }

    private static EventoWebhook traduzirCobranca(JsonNode cobranca, String referencia) {
        String status = texto(cobranca, "status");
        JsonNode valor = cobranca.path("amount");
        long pago = valor.path("summary").path("paid").asLong(0);
        long estornado = valor.path("summary").path("refunded").asLong(0);
        String id = texto(cobranca, "id") + ":" + status + ":" + estornado;

        if (estornado > 0 || ("CANCELED".equals(status) && pago > 0)) {
            // estorno parcial nao tira o acesso
            boolean total = "CANCELED".equals(status) || estornado >= pago;
            return new EventoWebhook(id, total ? "PAYMENT_REFUNDED" : "PAYMENT_PARTIALLY_REFUNDED",
                    "", "", referencia, null, false);
        }
        if ("PAID".equals(status)) {
            String quando = texto(cobranca, "paid_at").isEmpty()
                    ? texto(cobranca, "created_at") : texto(cobranca, "paid_at");
            return new EventoWebhook(id, "PAYMENT_CONFIRMED", "", "", referencia, fimDoDia(quando), true,
                    valor.path("value").asLong(-1), texto(valor, "currency"));
        }
        // WAITING, IN_ANALYSIS, DECLINED, CANCELED sem pagamento: registra, sem efeito
        return new EventoWebhook(id, "PAYMENT_" + status, "", "", referencia, null, false);
    }

    /** Eventos da API de Pagamentos Recorrentes (renovação, atraso, cancelamento). */
    private static EventoWebhook traduzirAssinatura(JsonNode raiz) {
        String evento = texto(raiz, "event");
        JsonNode r = raiz.path("resource");
        String recurso = texto(r, "id");
        if (recurso.isEmpty()) {
            throw new IllegalArgumentException("Evento sem recurso.");
        }
        String status = texto(r, "status");
        String quando = texto(r, "updated_at").isEmpty() ? texto(r, "created_at") : texto(r, "updated_at");
        String id = cortar(recurso + ":" + evento + ":" + status + ":" + quando, 120);
        if (!recurso.startsWith("SUBS_")) {
            // plano, cupom, assinante, estorno: fica registrado, sem mudar acesso
            return new EventoWebhook(id, evento, "", "", "", null, false);
        }

        boolean atrasada = "OVERDUE".equals(status) || "PENDING_ACTION".equals(status);
        boolean pago = false;
        String tipo = evento;
        switch (evento) {
            case "subscription.recurrence", "subscription.updated" -> {
                if (atrasada) {
                    tipo = "PAYMENT_OVERDUE";
                } else if (evento.endsWith("recurrence") && "ACTIVE".equals(status)) {
                    tipo = "PAYMENT_CONFIRMED";
                    pago = true;
                }
            }
            case "subscription.canceled", "subscription.expired" -> tipo = "SUBSCRIPTION_DELETED";
            case "subscription.suspended" -> tipo = "SUBSCRIPTION_INACTIVATED";
            default -> {
                // initial, activated, migrated: so' servem para guardar o id da assinatura
            }
        }
        // Sem valor (-1): quem assinou antes de um reajuste renova pelo preco antigo, e isso e' certo.
        return new EventoWebhook(id, tipo, recurso, "", texto(r, "reference_id"),
                pago ? fimDoDia(quando) : null, pago, -1L, "", texto(r.path("plan"), "id"));
    }

    /**
     * Fim do dia do pagamento, em Brasília. O período conta daqui: assim o acesso não cai entre a
     * hora em que o aluno assinou e a hora em que o PagBank cobra a renovação no mês seguinte, e dois
     * avisos da mesma cobrança dão exatamente o mesmo vencimento.
     */
    private static Instant fimDoDia(String dataHora) {
        try {
            return OffsetDateTime.parse(dataHora).atZoneSameInstant(FUSO).toLocalDate()
                    .atTime(LocalTime.of(23, 59, 59)).atZone(FUSO).toInstant();
        } catch (java.time.format.DateTimeParseException e) {
            return null; // data inesperada nao derruba o webhook
        }
    }

    // ---------------------------------------------------------------- HTTP

    private JsonNode chamar(String metodo, String url, Map<String, Object> corpo) {
        String rota = metodo + " " + URI.create(url).getPath();
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + token())
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .method(metodo, corpo == null ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(corpo),
                                    StandardCharsets.UTF_8));
            HttpResponse<String> resp = http.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = resp.statusCode();
            // O sandbox responde 403 em /public-keys ate com token valido: la o 403 nao acusa o token.
            if (status == 401 || (status == 403 && !rota.endsWith("/public-keys"))) {
                log.error("PagBank recusou o token em {} (HTTP {}). Confira PAGBANK_TOKEN e PAGBANK_BASE_URL: "
                        + "o token de sandbox nao vale em producao, e producao exige homologacao.", rota, status);
                throw new IllegalStateException("O gateway de pagamento recusou a operacao.");
            }
            if (status >= 400) {
                log.warn("PagBank {} respondeu {}: {}", rota, status, cortar(limpo(resp.body()), 300));
                if (status == 400 && corpo != null) {
                    throw new IllegalArgumentException(mensagemParaAluno(resp.body()));
                }
                throw new IllegalStateException("O gateway de pagamento recusou a operacao.");
            }
            return limpo(resp.body()).isEmpty() ? mapper.createObjectNode() : mapper.readTree(resp.body());
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Nao foi possivel falar com o gateway de pagamento.");
        } catch (Exception e) {
            log.warn("Falha ao falar com o PagBank em {}", rota, e);
            throw new IllegalStateException("Nao foi possivel falar com o gateway de pagamento.");
        }
    }

    /** Traduz o campo recusado (HTTP 400) numa frase útil. O texto original fica só no log. */
    String mensagemParaAluno(String corpo) {
        try {
            for (JsonNode erro : mapper.readTree(corpo == null ? "" : corpo).path("error_messages")) {
                String campo = texto(erro, "parameter_name");
                if (campo.contains("tax_id")) {
                    return "O PagBank recusou o CPF/CNPJ. Confira os números.";
                }
                if (campo.contains("phone")) {
                    return "O PagBank recusou o telefone. Informe um celular com DDD.";
                }
                if (campo.contains("customer.name")) {
                    return "O PagBank recusou o nome. Informe nome e sobrenome, como no CPF.";
                }
                if (campo.contains("email")) {
                    return "O PagBank recusou o e-mail da sua conta. Confira o e-mail no seu perfil.";
                }
            }
        } catch (RuntimeException ignorado) {
            // corpo fora do formato: cai na mensagem generica
        }
        return "Não foi possível abrir o pagamento agora. Tente de novo em alguns minutos ou fale com o suporte.";
    }

    private static String texto(JsonNode no, String campo) {
        return no == null ? "" : no.path(campo).asText("");
    }

    private static String limpo(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static String semBarra(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String cortar(String valor, int max) {
        return valor.length() > max ? valor.substring(0, max) : valor;
    }
}
