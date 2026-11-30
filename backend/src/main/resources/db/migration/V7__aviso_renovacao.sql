-- Marca quando o aluno foi avisado de que o acesso pago termina em breve (plano pago por Pix,
-- que nao renova sozinho). Evita mandar o mesmo aviso todo dia; zera a cada novo pagamento.
ALTER TABLE assinaturas ADD COLUMN aviso_renovacao_em TIMESTAMP(6) WITH TIME ZONE;
