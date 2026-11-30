package com.concurso.service;

import java.time.Instant;

/**
 * Fato de cobrança que merece e-mail ao aluno. Publicado dentro da transação do webhook e
 * entregue pelo {@link AvisosCobrancaService} só depois do commit.
 */
public record AvisoCobranca(Long usuarioId, Tipo tipo, String plano, Instant periodoFim) {

    public enum Tipo {
        /** Primeira ativação ou volta do atraso. */
        PAGAMENTO_CONFIRMADO,
        /** Renovação do cartão falhou: aluno entra na carência. */
        PAGAMENTO_EM_ATRASO,
        /** Plano sem renovação automática (Pix) termina em poucos dias. */
        ACESSO_TERMINANDO
    }
}
