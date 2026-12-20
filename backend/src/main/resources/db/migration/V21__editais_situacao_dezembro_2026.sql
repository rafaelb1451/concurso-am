-- Situacao dos editais conferida em 20/12/2026 (noticias de imprensa; confirmar no edital oficial).
-- So' mexe nos que ainda estao A_CONFIRMAR: o que o admin ja decidiu pelo painel nao e' desfeito.
UPDATE editais SET situacao='ENCERRADO', inscricoes_inicio='2026-11-11', inscricoes_fim='2026-12-14', data_prova='2027-01-24', vagas=139, atualizado_em=CURRENT_TIMESTAMP WHERE certame='PC-AC' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='ABERTO', inscricoes_inicio='2026-11-30', inscricoes_fim='2027-01-04', vagas=5, atualizado_em=CURRENT_TIMESTAMP WHERE certame='DPE-AM' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='PREVISTO', inscricoes_inicio='2027-01-11', vagas=452, atualizado_em=CURRENT_TIMESTAMP WHERE certame='PC-TO' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='ENCERRADO', inscricoes_inicio='2026-08-31', inscricoes_fim='2026-09-29', data_prova='2026-12-06', vagas=17, atualizado_em=CURRENT_TIMESTAMP WHERE certame='MANAUSPREV' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='ENCERRADO', inscricoes_fim='2026-10-01', data_prova='2026-11-29', vagas=2000, atualizado_em=CURRENT_TIMESTAMP WHERE certame='SEDUC-PA' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='ENCERRADO', inscricoes_inicio='2026-01-13', inscricoes_fim='2026-02-13', data_prova='2026-03-22', atualizado_em=CURRENT_TIMESTAMP WHERE certame='SEFAZ-PA' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='ENCERRADO', atualizado_em=CURRENT_TIMESTAMP WHERE certame='TRF4-TI' AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='AUTORIZADO', atualizado_em=CURRENT_TIMESTAMP WHERE certame IN ('PM-AC','PC-PA','SEDUC-AM') AND situacao='A_CONFIRMAR';
UPDATE editais SET situacao='PREVISTO', atualizado_em=CURRENT_TIMESTAMP WHERE certame IN ('PC-AM','PM-RR','PM-RR-SOLDADO','TJ-AM','SESAU-RO') AND situacao='A_CONFIRMAR';
