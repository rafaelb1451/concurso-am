-- Troca do gateway de pagamento: Asaas (conta encerrada) -> PagBank.

-- O checkout recorrente do PagBank devolve so' o id do plano; o da assinatura chega depois, no
-- webhook. O plano e' unico por checkout e liga um ao outro.
ALTER TABLE assinaturas ADD COLUMN gateway_plano_id VARCHAR(80);
CREATE INDEX idx_assinatura_gateway_plano ON assinaturas (gateway_plano_id);

-- Com a conta do Asaas encerrada, nenhuma assinatura de la' renova. Quem ja' pagou mantem o acesso
-- ate' o fim do periodo; a tela passa a mostrar "acesso ate'" em vez de prometer renovacao.
-- EM_ATRASO fica como esta': a carencia em curso termina sozinha.
UPDATE assinaturas
   SET status = 'CANCELADA', cancela_no_fim = TRUE
 WHERE gateway = 'asaas' AND status = 'ATIVA' AND periodo_fim IS NOT NULL;
