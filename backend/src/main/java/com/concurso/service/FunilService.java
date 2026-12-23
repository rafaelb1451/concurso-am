package com.concurso.service;

import com.concurso.domain.EventoFunil;
import com.concurso.repo.EventoFunilRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Funil de conversão: visita → prática grátis → planos → cadastro → checkout → pagamento.
 *
 * <p>As etapas anônimas (antes da conta) chegam do navegador por {@code POST /api/publico/evento}
 * com um id aleatório de visitante — sem IP, sem e-mail, sem cookie de terceiros. Cadastro,
 * checkout criado e pagamento vêm das tabelas que já existem, então não há como dessincronizar.
 * Eventos com mais de {@link #RETENCAO_DIAS} dias são apagados todo dia.</p>
 */
@Service
public class FunilService {

    private static final Logger log = LoggerFactory.getLogger(FunilService.class);

    /** Etapas que o navegador pode registrar (qualquer outra é recusada). */
    public static final Set<String> TIPOS = Set.of(
            "visita", "pratica_iniciada", "pratica_concluida", "planos_visto", "cadastro_aberto", "checkout_iniciado");

    static final int RETENCAO_DIAS = 180;
    /** Cada anúncio usa a própria origem (meta-c1, google-pm…), então o painel precisa de folga. */
    static final int MAX_ORIGENS = 50;
    private static final Pattern VISITANTE = Pattern.compile("[A-Za-z0-9-]{8,36}");
    private static final Pattern ORIGEM = Pattern.compile("[a-z0-9._-]{1,60}");
    private static final Set<String> PAGAMENTO_CONFIRMADO = Set.of("PAYMENT_CONFIRMED", "PAYMENT_RECEIVED");

    private final EventoFunilRepository eventos;

    public FunilService(EventoFunilRepository eventos) {
        this.eventos = eventos;
    }

    /**
     * Grava uma etapa. Entrada inválida é ignorada em silêncio (devolve false): é telemetria,
     * não pode atrapalhar o visitante nem virar mensagem de erro.
     */
    @Transactional
    public boolean registrar(String tipo, String visitante, String origem) {
        if (tipo == null || !TIPOS.contains(tipo) || visitante == null || !VISITANTE.matcher(visitante).matches()) {
            return false;
        }
        String o = origem == null ? null : origem.strip().toLowerCase();
        if (o != null && (o.isEmpty() || !ORIGEM.matcher(o).matches())) {
            o = null;
        }
        eventos.save(new EventoFunil(tipo, visitante, o));
        return true;
    }

    public record Etapa(String chave, String rotulo, long total) {
    }

    /** Visitantes distintos da origem em cada etapa de {@link #TIPOS} (zero quando ninguém chegou). */
    public record Origem(String origem, Map<String, Long> etapas) {
    }

    public record Resumo(int dias, List<Etapa> etapas, List<Origem> origens) {
    }

    @Transactional(readOnly = true)
    public Resumo resumo(int dias) {
        int d = Math.max(1, Math.min(dias, RETENCAO_DIAS));
        Instant desde = Instant.now().minus(Duration.ofDays(d));
        Map<String, Long> porTipo = new HashMap<>();
        for (Object[] linha : eventos.visitantesPorTipo(desde)) {
            porTipo.put((String) linha[0], ((Number) linha[1]).longValue());
        }
        List<Etapa> etapas = new ArrayList<>();
        etapas.add(new Etapa("visita", "Visitantes", porTipo.getOrDefault("visita", 0L)));
        etapas.add(new Etapa("pratica_iniciada", "Começaram a prática grátis", porTipo.getOrDefault("pratica_iniciada", 0L)));
        etapas.add(new Etapa("pratica_concluida", "Terminaram as 10 questões", porTipo.getOrDefault("pratica_concluida", 0L)));
        etapas.add(new Etapa("planos_visto", "Viram os planos", porTipo.getOrDefault("planos_visto", 0L)));
        etapas.add(new Etapa("cadastro", "Criaram conta", eventos.cadastrosDesde(desde)));
        etapas.add(new Etapa("checkout_iniciado", "Abriram o checkout", porTipo.getOrDefault("checkout_iniciado", 0L)));
        etapas.add(new Etapa("checkout", "Checkouts criados no PagBank", eventos.checkoutsDesde(desde)));
        etapas.add(new Etapa("pagamento", "Pagaram", eventos.pagantesDesde(desde, PAGAMENTO_CONFIRMADO)));

        return new Resumo(d, etapas, origens(desde));
    }

    /** As origens com mais visitas primeiro; empate (ou etapa sem visita) decide pelo nome. */
    private List<Origem> origens(Instant desde) {
        Map<String, Map<String, Long>> porOrigem = new HashMap<>();
        for (Object[] linha : eventos.visitantesPorOrigemETipo(desde)) {
            porOrigem.computeIfAbsent((String) linha[0], o -> {
                Map<String, Long> zeradas = new HashMap<>();
                TIPOS.forEach(t -> zeradas.put(t, 0L));
                return zeradas;
            }).put((String) linha[1], ((Number) linha[2]).longValue());
        }
        return porOrigem.entrySet().stream()
                .map(e -> new Origem(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong((Origem o) -> o.etapas().get("visita")).reversed()
                        .thenComparing(Origem::origem))
                .limit(MAX_ORIGENS)
                .toList();
    }

    /** Retenção: apaga eventos antigos todo dia às 04:20 (horário de Brasília). */
    @Scheduled(cron = "0 20 4 * * *", zone = "America/Sao_Paulo")
    @Transactional
    public void apagarAntigos() {
        int n = eventos.apagarAntesDe(Instant.now().minus(Duration.ofDays(RETENCAO_DIAS)));
        if (n > 0) {
            log.info("Funil: {} evento(s) com mais de {} dias apagado(s).", n, RETENCAO_DIAS);
        }
    }
}
