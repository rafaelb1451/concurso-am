package com.concurso.service;

import com.concurso.integration.payment.PaymentGateway;

/**
 * Valida e normaliza os dados de cobrança ANTES de chamar o gateway.
 *
 * <p>O checkout hospedado do Asaas recusa a sessão inteira se faltar telefone, CEP ou endereço,
 * ou se o CPF/CNPJ for inválido — e devolvia ao aluno só "Operação temporariamente
 * indisponível". Conferindo aqui, o aluno recebe a mensagem do campo que precisa corrigir.</p>
 */
public final class DadosClienteCheckout {

    private DadosClienteCheckout() {
    }

    /** @return os dados com CPF/CNPJ, telefone e CEP só com dígitos e textos aparados */
    public static PaymentGateway.DadosCliente validar(PaymentGateway.DadosCliente c) {
        if (c == null) {
            throw new IllegalArgumentException("Preencha os dados de cobrança.");
        }
        String doc = digitos(c.cpfCnpj());
        if (doc.length() == 11) {
            if (!cpfValido(doc)) {
                throw new IllegalArgumentException("CPF inválido. Confira os números.");
            }
        } else if (doc.length() == 14) {
            if (!cnpjValido(doc)) {
                throw new IllegalArgumentException("CNPJ inválido. Confira os números.");
            }
        } else {
            throw new IllegalArgumentException("Informe um CPF (11 dígitos) ou CNPJ (14 dígitos).");
        }

        String telefone = digitos(c.telefone());
        if (telefone.startsWith("55") && telefone.length() > 11) {
            telefone = telefone.substring(2);
        }
        if (telefone.length() < 10 || telefone.length() > 11) {
            throw new IllegalArgumentException("Informe o telefone com DDD (10 ou 11 dígitos).");
        }

        String cep = digitos(c.cep());
        if (cep.length() != 8) {
            throw new IllegalArgumentException("Informe o CEP com 8 dígitos.");
        }

        String endereco = obrigatorio(c.endereco(), "Informe o endereço (rua).");
        String numero = obrigatorio(c.numero(), "Informe o número do endereço (use S/N se não houver).");
        String bairro = obrigatorio(c.bairro(), "Informe o bairro.");

        return new PaymentGateway.DadosCliente(
                c.nome(), c.email(), doc, telefone, cep, endereco, numero, bairro);
    }

    private static String obrigatorio(String valor, String mensagem) {
        String v = valor == null ? "" : valor.trim();
        if (v.isEmpty()) {
            throw new IllegalArgumentException(mensagem);
        }
        if (v.length() > 120) {
            v = v.substring(0, 120);
        }
        return v;
    }

    static String digitos(String valor) {
        if (valor == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char ch : valor.toCharArray()) {
            if (ch >= '0' && ch <= '9') {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    static boolean cpfValido(String cpf) {
        if (cpf.chars().distinct().count() == 1) {
            return false;
        }
        int d1 = digitoVerificador(cpf, 9, 10);
        int d2 = digitoVerificador(cpf, 10, 11);
        return d1 == cpf.charAt(9) - '0' && d2 == cpf.charAt(10) - '0';
    }

    private static int digitoVerificador(String cpf, int tamanho, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (cpf.charAt(i) - '0') * (pesoInicial - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }

    static boolean cnpjValido(String cnpj) {
        if (cnpj.chars().distinct().count() == 1) {
            return false;
        }
        int[] p1 = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        int[] p2 = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
        return dvCnpj(cnpj, p1) == cnpj.charAt(12) - '0' && dvCnpj(cnpj, p2) == cnpj.charAt(13) - '0';
    }

    private static int dvCnpj(String cnpj, int[] pesos) {
        int soma = 0;
        for (int i = 0; i < pesos.length; i++) {
            soma += (cnpj.charAt(i) - '0') * pesos[i];
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
