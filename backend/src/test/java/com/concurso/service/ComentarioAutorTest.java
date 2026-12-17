package com.concurso.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ComentarioAutorTest {

    @Test
    void nuncaExibeEmailNemSobrenomeInteiro() {
        assertEquals("Ana L.", ComentarioService.autor("Ana Souza Lima"));
        assertEquals("Aluno", ComentarioService.autor("ana@exemplo.com"));
        assertEquals("Ana", ComentarioService.autor("Ana ana@exemplo.com"));
        assertEquals("Aluno", ComentarioService.autor("  "));
    }
}
