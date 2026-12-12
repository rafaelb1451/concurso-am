package com.concurso.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Destino interno dos erros do container. Acessado direto (sem erro real), responde 404 limpo em
 * vez de um 500 sem causa; sem detalhe técnico em nenhum caso.
 */
@RestController
public class ErroController implements ErrorController {

    @RequestMapping("/error")
    public ResponseEntity<Map<String, String>> erro(HttpServletRequest req) {
        Object atributo = req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int status = atributo instanceof Integer i && i >= 400 && i < 600 ? i : 404;
        String mensagem = status == 404 ? "Recurso não encontrado."
                : status < 500 ? "Requisição inválida." : "Erro interno. Tente novamente.";
        return ResponseEntity.status(status).body(Map.of("message", mensagem));
    }
}
