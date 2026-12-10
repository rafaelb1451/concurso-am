package com.concurso.seo;

import com.concurso.web.SessaoCookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Google AdSense nas paginas publicas de conteudo. <b>Desligado por padrao.</b>
 *
 * <ul>
 *   <li>{@code ADSENSE_PUBLISHER_ID} sozinho so' verifica o site: meta tag e linha do ads.txt.</li>
 *   <li>{@code ADSENSE_HABILITADO=true} liga aviso de consentimento e blocos. O script do Google so'
 *       carrega depois do "Aceitar" ({@code publicidade/consentimento.js}).</li>
 *   <li>Nunca ha anuncio para quem esta logado (a pagina divide a origem com o app), nem em pagina
 *       curta: a politica do Google proibe anuncio em tela sem conteudo proprio suficiente.</li>
 * </ul>
 */
@Component
public class Anuncios {

    public enum Formato {
        /** No fim do texto. */
        ARTIGO,
        /** Entre itens de uma lista. */
        LISTA,
        /** Na margem direita, so' em tela larga. */
        LATERAL;

        /** Marca no corpo da pagina onde o bloco entra (ou some, se nao houver anuncio). */
        String marca() {
            return "<!--anuncio:" + name() + "-->";
        }
    }

    /** O que muda na pagina: {@code csp} nulo = pagina comum, sem anuncio. */
    public record Pagina(String corpo, String cabeca, String rodape, String csp) {
    }

    static final int MINIMO_PALAVRAS = 300;

    private static final Logger log = LoggerFactory.getLogger(Anuncios.class);
    private static final Pattern PUBLISHER = Pattern.compile("ca-pub-\\d{16}");
    private static final Pattern SLOT = Pattern.compile("\\d{6,20}");

    private final SecureRandom sorteio = new SecureRandom();
    private final String publisher;
    private final boolean ativo;
    private final Map<Formato, String> slots = new EnumMap<>(Formato.class);
    private final String script = recurso("publicidade/consentimento.js");
    private final String css = recurso("publicidade/publicidade.css");

    public Anuncios(@Value("${concurso.adsense.habilitado:false}") boolean habilitado,
                    @Value("${concurso.adsense.publisher-id:}") String publisherId,
                    @Value("${concurso.adsense.slot-artigo:}") String slotArtigo,
                    @Value("${concurso.adsense.slot-lista:}") String slotLista,
                    @Value("${concurso.adsense.slot-lateral:}") String slotLateral) {
        String id = publisherId.strip();
        this.publisher = PUBLISHER.matcher(id).matches() ? id : "";
        if (!id.isEmpty() && publisher.isEmpty()) {
            log.warn("ADSENSE_PUBLISHER_ID ignorado: o formato esperado e' ca-pub- seguido de 16 digitos");
        }
        slot(Formato.ARTIGO, slotArtigo);
        slot(Formato.LISTA, slotLista);
        slot(Formato.LATERAL, slotLateral);
        this.ativo = habilitado && !publisher.isEmpty() && !slots.isEmpty();
        if (habilitado && !ativo) {
            log.warn("ADSENSE_HABILITADO=true sem publisher ou sem bloco valido: anuncios seguem desligados");
        }
    }

    public boolean ativo() {
        return ativo;
    }

    /** Verificacao de propriedade (meta tag); vazio enquanto nao houver publisher. */
    public String metaVerificacao() {
        return publisher.isEmpty() ? ""
                : "<meta name=\"google-adsense-account\" content=\"" + publisher + "\">";
    }

    public String adsTxt() {
        if (publisher.isEmpty()) {
            return """
                    # ads.txt - nenhum vendedor autorizado ainda.
                    # A linha do Google aparece aqui quando ADSENSE_PUBLISHER_ID for preenchido:
                    # google.com, pub-0000000000000000, DIRECT, f08c47fec0942fa0
                    """;
        }
        // o ultimo campo identifica o Google na certificacao TAG: e' igual para todos os sites
        return "google.com, " + publisher.substring("ca-".length()) + ", DIRECT, f08c47fec0942fa0\n";
    }

    /** Troca as marcas do corpo pelos blocos, se esta visita puder ver anuncio; senao, apaga as marcas. */
    public Pagina aplicar(HttpServletRequest req, String corpo) {
        boolean exibir = ativo && SessaoCookie.ler(req) == null && palavras(corpo) >= MINIMO_PALAVRAS;
        String saida = corpo;
        boolean temBloco = false;
        for (Formato f : Formato.values()) {
            String bloco = exibir && slots.containsKey(f) ? bloco(f) : "";
            temBloco |= !bloco.isEmpty() && saida.contains(f.marca());
            saida = saida.replace(f.marca(), bloco);
        }
        if (!temBloco) {
            return new Pagina(saida, "", "", null);
        }
        byte[] aleatorio = new byte[16];
        sorteio.nextBytes(aleatorio);
        String nonce = Base64.getEncoder().encodeToString(aleatorio);
        String cabeca = "<style>" + css + "</style>\n<script nonce=\"" + nonce + "\" data-cliente=\""
                + publisher + "\">" + script + "</script>";
        return new Pagina(saida, cabeca, AVISO, csp(nonce));
    }

    /**
     * O AdSense troca de dominio com o tempo e o Google so' da' suporte a CSP estrita com nonce
     * (support.google.com/adsense/answer/16283098). Vale so' nas paginas com anuncio: o app
     * continua com a CSP fechada do Caddyfile.
     */
    private static String csp(String nonce) {
        return "object-src 'none'; base-uri 'none'; frame-ancestors 'none'; form-action 'self'; "
                + "script-src 'nonce-" + nonce + "' 'unsafe-inline' 'unsafe-eval' 'strict-dynamic' https: http:";
    }

    private String bloco(Formato f) {
        String classe = f == Formato.LATERAL ? "anuncio anuncio-lateral" : "anuncio";
        String formato = f == Formato.LATERAL ? "data-ad-format=\"vertical\""
                : "data-ad-format=\"auto\" data-full-width-responsive=\"true\"";
        return "<aside class=\"" + classe + "\" aria-label=\"Publicidade\"><span>Publicidade</span>"
                + "<ins class=\"adsbygoogle\" data-ad-client=\"" + publisher + "\" data-ad-slot=\""
                + slots.get(f) + "\" " + formato + "></ins></aside>";
    }

    static int palavras(String html) {
        String texto = html.replaceAll("<[^>]*>", " ").strip();
        return texto.isEmpty() ? 0 : texto.split("\\s+").length;
    }

    private void slot(Formato f, String valor) {
        String v = valor.strip();
        if (SLOT.matcher(v).matches()) {
            slots.put(f, v);
        } else if (!v.isEmpty()) {
            log.warn("Bloco de anuncio {} ignorado: o slot tem so' numeros", f);
        }
    }

    private static String recurso(String caminho) {
        try {
            return new ClassPathResource(caminho).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** "Aceitar" e "Rejeitar" com o mesmo peso visual: recusar nao pode ser mais dificil. */
    private static final String AVISO = """
            <section id="consentimento" aria-label="Cookies de publicidade" tabindex="-1" hidden><div>
              <p><strong>Cookies de publicidade</strong>
              Se você aceitar, esta página mostra anúncios do Google, que usa cookies e pode personalizá-los
              conforme suas visitas a este e a outros sites. Se rejeitar, nenhum anúncio é carregado e o conteúdo
              continua igual. Veja a <a href="/privacidade.html#publicidade">Política de Privacidade</a>.</p>
              <button type="button" data-consentimento="rejeitar">Rejeitar</button>
              <button type="button" data-consentimento="aceitar">Aceitar</button>
            </div></section>
            """;
}
