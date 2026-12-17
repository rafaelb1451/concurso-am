-- Questao tirada ou devolvida pelo painel do admin: as revisoes do boot nao desfazem a decisao.
ALTER TABLE questions ADD COLUMN circulacao_manual BOOLEAN NOT NULL DEFAULT FALSE;
