package com.concurso.integration.payment;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsaasMensagemTest {

    private final AsaasGateway gateway = new AsaasGateway("", "", "https://api-sandbox.asaas.com/v3", "",
            new ObjectMapper());

    @Test
    void semChavePixViraMensagemSobrePix() {
        String m = gateway.mensagemParaAluno("{\"errors\":[{\"code\":\"invalid_object\","
                + "\"description\":\"Para gerar cobranças com Pix é necessário criar uma chave Pix no Asaas.\"}]}");
        assertTrue(m.contains("Pix está indisponível"), m);
    }

    @Test
    void campoFaltandoRepassaADescricao() {
        String m = gateway.mensagemParaAluno("{\"errors\":[{\"code\":\"invalid_object\","
                + "\"description\":\"O campo phoneNumber deve ser informado.\"}]}");
        assertTrue(m.contains("phoneNumber"), m);
    }

    @Test
    void corpoEstranhoTemMensagemGenerica() {
        assertEquals("O Asaas recusou os dados de cobrança. Confira CPF, telefone e endereço.",
                gateway.mensagemParaAluno("<html>"));
    }
}
