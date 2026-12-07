-- Lembrete de checkout abandonado: quando o aviso foi enviado (nulo = nunca). Um por aluno a cada
-- 30 dias; ver CheckoutAbandonadoService.
ALTER TABLE assinaturas ADD COLUMN lembrete_checkout_em TIMESTAMP WITH TIME ZONE;
