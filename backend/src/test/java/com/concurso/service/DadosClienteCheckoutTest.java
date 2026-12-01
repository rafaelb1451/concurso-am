package com.concurso.service;

import com.concurso.integration.payment.PaymentGateway;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DadosClienteCheckoutTest {

    private static PaymentGateway.DadosCliente dados(String doc, String tel, String cep,
                                                     String end, String num, String bairro) {
        return new PaymentGateway.DadosCliente("Aluno", "a@b.com", doc, tel, cep, end, num, bairro);
    }

    @Test
    void normalizaDadosValidos() {
        PaymentGateway.DadosCliente ok = DadosClienteCheckout.validar(
                dados("249.715.637-92", "+55 (92) 98765-4321", "69000-000", " Rua A ", "10", "Centro"));
        assertEquals("24971563792", ok.cpfCnpj());
        assertEquals("92987654321", ok.telefone());
        assertEquals("69000000", ok.cep());
        assertEquals("Rua A", ok.endereco());
    }

    @Test
    void aceitaCnpjValido() {
        DadosClienteCheckout.validar(dados("11.222.333/0001-81", "9233334444", "69000000", "Rua", "1", "B"));
    }

    @Test
    void recusaCadaCampoFaltandoComMensagemDoCampo() {
        String ok = "24971563792";
        assertTrue(msg(dados("123", "92987654321", "69000000", "R", "1", "B")).contains("CPF"));
        assertTrue(msg(dados("24971563791", "92987654321", "69000000", "R", "1", "B")).contains("CPF inválido"));
        assertTrue(msg(dados(ok, "", "69000000", "R", "1", "B")).contains("telefone"));
        assertTrue(msg(dados(ok, "92987654321", "690", "R", "1", "B")).contains("CEP"));
        assertTrue(msg(dados(ok, "92987654321", "69000000", " ", "1", "B")).contains("endereço"));
        assertTrue(msg(dados(ok, "92987654321", "69000000", "R", "", "B")).contains("número"));
        assertTrue(msg(dados(ok, "92987654321", "69000000", "R", "1", null)).contains("bairro"));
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
