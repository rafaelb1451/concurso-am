package com.concurso.service;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitador de uso simples, em memoria, por chave logica (endpoint).
 *
 * <p>Existe para impedir que a API do tutor seja usada como torneira: sem isso, um loop de
 * requisicoes consome o saldo da conta da DeepSeek em minutos. A chave carrega o usuario ou o IP
 * (ex.: {@code "responder:" + usuarioId}), entao o limite e' por usuario/IP, nao global.</p>
 *
 * <p>Cada chave tem a propria janela: o padrao e' 1 minuto, mas limites de "por dia" (ex.: a
 * pratica gratuita) usam uma janela maior via {@link #exigir(String, int, long)}.</p>
 */
@Component
public class RateLimiter {

    private static final long JANELA_MS = 60_000;

    /** Fila de marcas de uma chave + a janela que aquela chave usa. */
    private record Entrada(Deque<Long> marcas, long janelaMs) {
    }

    private final Map<String, Entrada> janelas = new ConcurrentHashMap<>();

    /** Lanca excecao de estado quando a chave estoura o limite na janela de um minuto. */
    public void exigir(String chave, int maxPorMinuto) {
        exigir(chave, maxPorMinuto, JANELA_MS);
    }

    /** Lanca excecao de estado quando a chave estoura o limite dentro de {@code janelaMs}. */
    public void exigir(String chave, int maxPorJanela, long janelaMs) {
        long agora = System.currentTimeMillis();
        Entrada entrada = janelas.computeIfAbsent(chave, k -> new Entrada(new ArrayDeque<>(), janelaMs));
        Deque<Long> fila = entrada.marcas();
        synchronized (fila) {
            while (!fila.isEmpty() && agora - fila.peekFirst() > entrada.janelaMs()) {
                fila.pollFirst();
            }
            if (fila.size() >= maxPorJanela) {
                throw new IllegalStateException(
                        "Limite de uso atingido (" + maxPorJanela + " por janela). Aguarde e tente de novo.");
            }
            fila.addLast(agora);
        }
        limpar();
    }

    /**
     * Evita crescimento sem limite do mapa quando a chave inclui IP: descarta filas vazias
     * e, se ainda estiver grande, entradas com a ultima marca fora da janela <b>daquela chave</b>.
     */
    private void limpar() {
        if (janelas.size() < 2_000) {
            return;
        }
        long agora = System.currentTimeMillis();
        janelas.entrySet().removeIf(ent -> {
            Deque<Long> fila = ent.getValue().marcas();
            synchronized (fila) {
                Long ultima = fila.peekLast();
                return ultima == null || agora - ultima > ent.getValue().janelaMs();
            }
        });
    }
}
