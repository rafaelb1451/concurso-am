package com.concurso.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** O Asaas recusa o checkout com nome de uma palavra só; o servidor valida antes de chamá-lo. */
class NomeCobrancaTest {

    @Test
    void aceitaNomeESobrenomeEArrumaEspacos() {
        assertEquals("Maria da Silva", AssinaturaController.nomeCompleto("  Maria   da Silva "));
        assertEquals("João D'Ávila-Souza", AssinaturaController.nomeCompleto("João D'Ávila-Souza"));
    }

    @Test
    void recusaNomeDeUmaPalavraVazioOuComSimbolos() {
        assertThrows(IllegalArgumentException.class, () -> AssinaturaController.nomeCompleto("Rafael"));
        assertThrows(IllegalArgumentException.class, () -> AssinaturaController.nomeCompleto("  "));
        assertThrows(IllegalArgumentException.class, () -> AssinaturaController.nomeCompleto(null));
        assertThrows(IllegalArgumentException.class, () -> AssinaturaController.nomeCompleto("Maria S"));
        assertThrows(IllegalArgumentException.class, () -> AssinaturaController.nomeCompleto("Maria 123"));
    }
}
