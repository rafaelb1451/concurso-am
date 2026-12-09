-- Plano gratuito passa de 20 para 10 questões por dia (decisão de produto, 09/12/2026).
UPDATE planos SET limite_diario_questoes = 10 WHERE codigo = 'FREE';
