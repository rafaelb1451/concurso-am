-- Indices para as consultas por aluno que crescem com o uso:
-- modo de revisao (ultima resposta por questao) e limite diario do plano FREE (respostas do dia).
CREATE INDEX idx_attempts_usuario_questao_data ON attempts (usuario_id, question_id, criada_em);
CREATE INDEX idx_attempts_usuario_data ON attempts (usuario_id, criada_em);
CREATE INDEX idx_sessoes_estudo_usuario_data ON sessoes_estudo (usuario_id, criada_em);
