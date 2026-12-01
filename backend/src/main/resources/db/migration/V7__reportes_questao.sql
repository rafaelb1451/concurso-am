-- Aluno reporta erro em questao (gabarito, enunciado, comentario, lei desatualizada...).
-- usuario_id sem FK: ao excluir a conta o reporte e' anonimizado (usuario_id = NULL) e o
-- historico editorial continua valendo.
CREATE TABLE reportes_questao (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES questions(id),
    usuario_id BIGINT,
    motivo VARCHAR(30) NOT NULL,
    descricao VARCHAR(1000),
    status VARCHAR(20) NOT NULL DEFAULT 'ABERTO',
    resposta VARCHAR(1000),
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    resolvido_em TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_reportes_status ON reportes_questao (status, criado_em);
CREATE INDEX idx_reportes_question ON reportes_questao (question_id);
