-- Grafias da mesma banca viram um nome só no filtro (espelha QuestionPayload.bancaUnificada, que
-- cuida dos lotes novos). "A DEFINIR" era questão autoral de concurso sem banca escolhida.
UPDATE questions SET banca = 'CEBRASPE' WHERE UPPER(TRIM(banca)) IN ('CESPE/CEBRASPE', 'CESPE');
UPDATE questions SET banca = 'AOCP' WHERE UPPER(TRIM(banca)) = 'INSTITUTO AOCP';
UPDATE questions SET banca = 'ACCESS' WHERE UPPER(TRIM(banca)) = 'INSTITUTO ACCESS';
UPDATE questions SET banca = 'Instituto Consulplan' WHERE UPPER(TRIM(banca)) = 'CONSULPLAN';
UPDATE questions SET banca = NULL WHERE UPPER(TRIM(banca)) = 'A DEFINIR';
