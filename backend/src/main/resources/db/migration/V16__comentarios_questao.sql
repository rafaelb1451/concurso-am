-- Comentarios dos alunos nas questoes (visiveis a todos os alunos logados).
-- usuario_id sem FK, como nas demais tabelas do aluno: a exclusao da conta apaga as linhas.
CREATE TABLE comentarios_questao (
    id BIGSERIAL PRIMARY KEY,
    question_id BIGINT NOT NULL REFERENCES questions(id),
    usuario_id BIGINT NOT NULL,
    texto VARCHAR(1000) NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_comentarios_question ON comentarios_questao (question_id, criado_em);
CREATE INDEX idx_comentarios_usuario ON comentarios_questao (usuario_id);
