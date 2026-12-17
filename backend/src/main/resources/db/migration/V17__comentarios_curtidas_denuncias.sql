-- Respostas (um nivel), curtidas e denuncias de comentarios de questao.
-- Sem FK para usuarios: a exclusao da conta apaga as linhas (ver ComentarioService.excluirDoUsuario).
ALTER TABLE comentarios_questao ADD COLUMN parent_id BIGINT;
CREATE INDEX idx_comentarios_parent ON comentarios_questao (parent_id);

CREATE TABLE curtidas_comentario (
    id BIGSERIAL PRIMARY KEY,
    comentario_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    criada_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_curtida_comentario UNIQUE (comentario_id, usuario_id)
);
CREATE INDEX idx_curtidas_usuario ON curtidas_comentario (usuario_id);

CREATE TABLE denuncias_comentario (
    id BIGSERIAL PRIMARY KEY,
    comentario_id BIGINT NOT NULL,
    usuario_id BIGINT NOT NULL,
    motivo VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'ABERTA',
    criada_em TIMESTAMP WITH TIME ZONE NOT NULL,
    resolvida_em TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_denuncias_status ON denuncias_comentario (status, criada_em);
CREATE INDEX idx_denuncias_comentario ON denuncias_comentario (comentario_id);
CREATE INDEX idx_denuncias_usuario ON denuncias_comentario (usuario_id);
