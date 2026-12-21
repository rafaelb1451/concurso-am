-- Concurso da ANPD (Cebraspe): Edital nº 1, de 18/12/2026, publicado em 21/12/2026.
-- Cria a linha quando ainda nao existe (o seeder so' preenche titulo, orgao, cargo, banca, area e uf);
-- o que o admin ja decidiu pelo painel nao e' desfeito.
INSERT INTO editais (certame, titulo, orgao, cargo, banca, area, escolaridade, uf, situacao, inscricoes_inicio, inscricoes_fim, data_prova, vagas, remuneracao, link_oficial, atualizado_em)
SELECT 'ANPD', 'Agência Nacional de Proteção de Dados — Especialista em Regulação de Proteção de Dados', 'Agência Nacional de Proteção de Dados', 'Especialista em Regulação de Proteção de Dados', 'CEBRASPE', 'ADMINISTRATIVA', 'SUPERIOR', NULL, 'PREVISTO', '2026-12-28', '2027-01-25', '2027-04-18', 50, 'R$ 17.726,42', 'https://www.cebraspe.org.br/concursos/anpd_26', CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM editais WHERE certame = 'ANPD');
