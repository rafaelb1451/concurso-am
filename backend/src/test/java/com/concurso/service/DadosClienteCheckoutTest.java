package com.concurso.service;

import com.concurso.integration.payment.PaymentGateway;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DadosClienteCheckoutTest {

    private static PaymentGateway.DadosCliente dados(String doc, String tel) {
        return new PaymentGateway.DadosCliente("Aluno", "a@b.com", doc, tel);
    }

    @Test
    void normalizaDadosValidos() {
        PaymentGateway.DadosCliente ok = DadosClienteCheckout.validar(
                dados("249.715.637-92", "+55 (92) 98765-4321"));
        assertEquals("24971563792", ok.cpfCnpj());
        assertEquals("92987654321", ok.telefone());
    }

    @Test
    void aceitaCnpjValido() {
        DadosClienteCheckout.validar(dados("11.222.333/0001-81", "9233334444"));
    }

    @Test
    void recusaCadaCampoFaltandoComMensagemDoCampo() {
        String ok = "24971563792";
        assertTrue(msg(dados("123", "92987654321")).contains("CPF"));
        assertTrue(msg(dados("24971563791", "92987654321")).contains("CPF inválido"));
        assertTrue(msg(dados(ok, "")).contains("telefone"));
    }

    @Test
    void cpfComTodosDigitosIguaisEInvalido() {
        assertFalse(DadosClienteCheckout.cpfValido("11111111111"));
        assertTrue(DadosClienteCheckout.cpfValido("24971563792"));
    }

    private static String msg(PaymentGateway.DadosCliente d) {
        return assertThrows(IllegalArgumentException.class, () -> DadosClienteCheckout.validar(d)).getMessage();
    }
}
