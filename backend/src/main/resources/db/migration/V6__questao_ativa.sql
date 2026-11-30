-- Questao em circulacao. false tira a questao das listagens, do simulado e da pratica gratuita
-- sem apagar: as tentativas antigas (attempts.question_id) continuam validas.
ALTER TABLE questions ADD COLUMN ativa BOOLEAN NOT NULL DEFAULT TRUE;
