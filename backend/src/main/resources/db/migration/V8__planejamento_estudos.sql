-- Planejamento de estudos: editais verticalizados, progresso por topico, plano/cronograma,
-- revisao espacada e sessoes de estudo classificadas (teoria, questoes, revisao).
-- usuario_id sem FK, como nas demais tabelas do aluno: a exclusao da conta apaga as linhas
-- explicitamente (ExclusaoContaService).

CREATE TABLE editais (
    id BIGSERIAL PRIMARY KEY,
    certame VARCHAR(20) NOT NULL,
    titulo VARCHAR(200) NOT NULL,
    orgao VARCHAR(160) NOT NULL,
    cargo VARCHAR(200) NOT NULL,
    banca VARCHAR(40),
    area VARCHAR(20) NOT NULL,
    escolaridade VARCHAR(20) NOT NULL,
    uf VARCHAR(2),
    situacao VARCHAR(20) NOT NULL,
    inscricoes_inicio DATE,
    inscricoes_fim DATE,
    data_prova DATE,
    vagas INTEGER,
    remuneracao VARCHAR(80),
    link_oficial VARCHAR(300),
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_editais_certame UNIQUE (certame)
);
CREATE INDEX idx_editais_situacao ON editais (situacao, inscricoes_fim);

CREATE TABLE edital_topicos (
    id BIGSERIAL PRIMARY KEY,
    edital_id BIGINT NOT NULL REFERENCES editais(id),
    chave VARCHAR(200) NOT NULL,
    pai_chave VARCHAR(200),
    materia VARCHAR(60) NOT NULL,
    nome VARCHAR(200) NOT NULL,
    assunto VARCHAR(120),
    ordem INTEGER NOT NULL,
    peso INTEGER NOT NULL,
    questoes INTEGER NOT NULL,
    ativo BOOLEAN NOT NULL,
    CONSTRAINT uk_edital_topicos_chave UNIQUE (edital_id, chave)
);

CREATE TABLE progresso_topico (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    edital_id BIGINT NOT NULL REFERENCES editais(id),
    chave VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL,
    estudado_em DATE,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_progresso_topico UNIQUE (usuario_id, edital_id, chave)
);
CREATE INDEX idx_progresso_usuario ON progresso_topico (usuario_id, edital_id);

CREATE TABLE planos_estudo (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    edital_id BIGINT NOT NULL REFERENCES editais(id),
    modo VARCHAR(10) NOT NULL,
    min_seg INTEGER NOT NULL,
    min_ter INTEGER NOT NULL,
    min_qua INTEGER NOT NULL,
    min_qui INTEGER NOT NULL,
    min_sex INTEGER NOT NULL,
    min_sab INTEGER NOT NULL,
    min_dom INTEGER NOT NULL,
    bloco_minutos INTEGER NOT NULL,
    ciclo_posicao INTEGER NOT NULL,
    lembrete_email BOOLEAN NOT NULL,
    ultimo_lembrete DATE,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_planos_estudo_usuario UNIQUE (usuario_id)
);

CREATE TABLE plano_materias (
    id BIGSERIAL PRIMARY KEY,
    plano_id BIGINT NOT NULL REFERENCES planos_estudo(id) ON DELETE CASCADE,
    materia VARCHAR(60) NOT NULL,
    dificuldade INTEGER NOT NULL,
    CONSTRAINT uk_plano_materias UNIQUE (plano_id, materia)
);

CREATE TABLE revisoes_agendadas (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    edital_id BIGINT NOT NULL REFERENCES editais(id),
    chave VARCHAR(200) NOT NULL,
    etapa INTEGER NOT NULL,
    devida_em DATE NOT NULL,
    feita_em TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uk_revisoes_agendadas UNIQUE (usuario_id, edital_id, chave, etapa)
);
CREATE INDEX idx_revisoes_pendentes ON revisoes_agendadas (usuario_id, devida_em);

ALTER TABLE sessoes_estudo ADD COLUMN tipo VARCHAR(10);
ALTER TABLE sessoes_estudo ADD COLUMN edital_id BIGINT;
ALTER TABLE sessoes_estudo ADD COLUMN chave VARCHAR(200);
