-- Funil de conversao anonimo: o que acontece ANTES da conta (visita, pratica gratis, planos,
-- checkout). Sem IP, sem e-mail e sem ligacao com a conta: "visitante" e' um id aleatorio
-- gerado no navegador. Cadastros e pagamentos vem das tabelas proprias (usuarios, eventos_pagamento).
CREATE TABLE eventos_funil (
    id BIGSERIAL PRIMARY KEY,
    tipo VARCHAR(30) NOT NULL,
    visitante VARCHAR(36) NOT NULL,
    origem VARCHAR(60),
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_eventos_funil_criado ON eventos_funil (criado_em, tipo);
