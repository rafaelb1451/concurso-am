-- Marcacoes do aluno em questoes: "tive duvida" (alimenta o modo de revisao).
-- usuario_id sem FK, como nas demais tabelas do aluno: a exclusao da conta apaga as linhas.
CREATE TABLE marcacoes_questao (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL REFERENCES questions(id),
    duvida BOOLEAN NOT NULL,
    atualizada_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_marcacoes_questao UNIQUE (usuario_id, question_id)
);
CREATE INDEX idx_marcacoes_usuario ON marcacoes_questao (usuario_id);
