-- Matérias unificadas (backend/revisoes/unificar-materias.json): a matéria das questões muda pelo
-- RevisaoLoader; aqui o progresso, as revisões, o plano e as sessões do aluno passam para as chaves
-- novas ("slug(matéria)/slug(assunto)"), senão ficariam presos em tópicos desativados.
-- Os tópicos novos são criados pelo EditalTopicosSync no boot.

CREATE TEMP TABLE chave_exata (de VARCHAR(200) PRIMARY KEY, para VARCHAR(200) NOT NULL) ON COMMIT DROP;
INSERT INTO chave_exata (de, para) VALUES
    ('direito-penal-e-processual-penal/crimes-contra-a-administracao-publica', 'direito-penal/crimes-contra-a-administracao-publica'),
    ('direito-penal-e-processual-penal/imputabilidade', 'direito-penal/imputabilidade'),
    ('direito-penal-e-processual-penal/penas-e-dosimetria', 'direito-penal/penas-e-dosimetria'),
    ('direito-penal-e-processual-penal/crimes-contra-a-pessoa', 'direito-penal/crimes-contra-a-pessoa'),
    ('direito-penal-e-processual-penal/crimes-contra-a-dignidade-sexual', 'direito-penal/crimes-contra-a-dignidade-sexual'),
    ('direito-penal-e-processual-penal/extincao-da-punibilidade', 'direito-penal/extincao-da-punibilidade'),
    ('direito-penal-e-processual-penal/crimes-contra-a-saude-publica', 'direito-penal/crimes-contra-a-saude-publica'),
    ('direito-penal-e-processual-penal/aplicacao-da-lei-penal', 'direito-penal/aplicacao-da-lei-penal'),
    ('direito-penal-e-processual-penal/crime-fato-tipico', 'direito-penal/crime-fato-tipico'),
    ('direito-penal-e-processual-penal/crime-tentativa', 'direito-penal/crime-tentativa'),
    ('direito-penal-e-processual-penal/arrependimento-posterior', 'direito-penal/arrependimento-posterior'),
    ('direito-penal-e-processual-penal/crime-impossivel', 'direito-penal/crime-impossivel'),
    ('direito-penal-e-processual-penal/erro-de-tipo', 'direito-penal/erro-de-tipo'),
    ('direito-penal-e-processual-penal/excludentes-de-ilicitude', 'direito-penal/excludentes-de-ilicitude'),
    ('direito-penal-e-processual-penal/imputabilidade-penal', 'direito-penal/imputabilidade-penal'),
    ('direito-penal-e-processual-penal/concurso-de-pessoas', 'direito-penal/concurso-de-pessoas'),
    ('direito-penal-e-processual-penal/penas-substituicao-por-restritivas-de-direitos', 'direito-penal/penas-substituicao-por-restritivas-de-direitos'),
    ('direito-penal-e-processual-penal/dosimetria-da-pena', 'direito-penal/dosimetria-da-pena'),
    ('direito-penal-e-processual-penal/prescricao-penal', 'direito-penal/prescricao-penal'),
    ('direito-penal-e-processual-penal/crimes-contra-o-patrimonio', 'direito-penal/crimes-contra-o-patrimonio'),
    ('direito-penal-e-processual-penal/teoria-do-crime', 'direito-penal/teoria-do-crime'),
    ('direito-penal-e-processual-penal/inquerito-policial', 'direito-processual-penal/inquerito-policial'),
    ('direito-penal-e-processual-penal/acao-penal', 'direito-processual-penal/acao-penal'),
    ('direito-penal-e-processual-penal/prisoes-e-cautelares', 'direito-processual-penal/prisoes-e-cautelares'),
    ('direito-penal-e-processual-penal/provas', 'direito-processual-penal/provas'),
    ('direito-penal-e-processual-penal/prisoes-e-medidas-cautelares', 'direito-processual-penal/prisoes-e-medidas-cautelares'),
    ('direito-penal-e-processual-penal/competencia', 'direito-processual-penal/competencia'),
    ('direito-penal-e-processual-penal/prisao-temporaria', 'direito-processual-penal/prisao-temporaria'),
    ('direito-penal-e-processual-penal/fianca', 'direito-processual-penal/fianca'),
    ('direito-penal-e-processual-penal/lei-de-drogas', 'legislacao-penal-especial/lei-de-drogas'),
    ('direito-penal-e-processual-penal/estatuto-do-desarmamento', 'legislacao-penal-especial/estatuto-do-desarmamento'),
    ('direito-penal-e-processual-penal/demais-assuntos', 'direito-penal/demais-assuntos'),
    ('historia-e-geografia-do-amazonas/colonizacao-e-drogas-do-sertao', 'historia-do-amazonas/colonizacao-e-drogas-do-sertao'),
    ('historia-e-geografia-do-amazonas/zona-franca-de-manaus', 'historia-do-amazonas/zona-franca-de-manaus'),
    ('historia-e-geografia-do-amazonas/cabanagem', 'historia-do-amazonas/cabanagem'),
    ('historia-e-geografia-do-amazonas/clube-da-madrugada', 'historia-do-amazonas/clube-da-madrugada'),
    ('historia-e-geografia-do-amazonas/formacao-politico-administrativa', 'historia-do-amazonas/formacao-politico-administrativa'),
    ('historia-e-geografia-do-amazonas/fronteiras-internacionais', 'geografia-do-amazonas/fronteiras-internacionais'),
    ('historia-e-geografia-do-amazonas/demais-assuntos', 'historia-do-amazonas/demais-assuntos'),
    ('nocoes-de-direito/seguranca-publica-na-constituicao', 'direito-constitucional/seguranca-publica-na-constituicao'),
    ('nocoes-de-direito/principios-da-administracao-publica', 'direito-administrativo/principios-da-administracao-publica'),
    ('nocoes-de-direito/demais-assuntos', 'direito-constitucional/demais-assuntos'),
    ('legislacao-estadual-de-rondonia/lc-620-2011-lei-organica-da-pge-ro', 'legislacao-estadual/lc-620-2011-lei-organica-da-pge-ro'),
    ('legislacao-estadual-de-rondonia/historia-e-geografia-de-rondonia', 'historia-e-geografia-de-rondonia/historia-e-geografia-de-rondonia'),
    ('legislacao-estadual-de-rondonia/demais-assuntos', 'legislacao-estadual/demais-assuntos'),
    ('legislacao-estadual-do-para/estabilidade-no-servico-publico', 'legislacao-estadual/estabilidade-no-servico-publico-pa'),
    ('legislacao-estadual-do-tocantins/estatuto-dos-servidores-estabilidade', 'legislacao-estadual/estatuto-dos-servidores-estabilidade-to');

CREATE TEMP TABLE chave_materia (de VARCHAR(200) PRIMARY KEY, para VARCHAR(200) NOT NULL) ON COMMIT DROP;
INSERT INTO chave_materia (de, para) VALUES
    ('nocoes-de-administracao', 'administracao-geral'),
    ('nocoes-de-administracao-publica', 'direito-administrativo'),
    ('etica-no-servico-publico', 'direito-administrativo'),
    ('nocoes-de-contabilidade', 'contabilidade'),
    ('contabilidade-de-custos', 'contabilidade'),
    ('contabilidade-publica', 'contabilidade'),
    ('matematica-financeira', 'matematica-financeira-e-estatistica'),
    ('medicina-legal-e-criminalistica', 'medicina-legal'),
    ('saude-publica', 'legislacao-do-sus'),
    ('jurisprudencia-previdenciaria', 'direito-previdenciario'),
    ('auditoria', 'controle-interno-e-auditoria'),
    ('legislacao-estadual-do-para', 'legislacao-estadual'),
    ('legislacao-estadual-do-tocantins', 'legislacao-estadual');

CREATE TEMP TABLE materia_nova (de VARCHAR(60), para VARCHAR(60), ordem INTEGER) ON COMMIT DROP;
INSERT INTO materia_nova (de, para, ordem) VALUES
    ('Direito Penal e Processual Penal', 'Direito Penal', 0),
    ('Direito Penal e Processual Penal', 'Direito Processual Penal', 1),
    ('Direito Penal e Processual Penal', 'Legislação Penal Especial', 2),
    ('História e Geografia do Amazonas', 'História do Amazonas', 3),
    ('História e Geografia do Amazonas', 'Geografia do Amazonas', 4),
    ('Noções de Direito', 'Direito Constitucional', 5),
    ('Noções de Direito', 'Direito Administrativo', 6),
    ('Noções de Administração', 'Administração Geral', 7),
    ('Noções de Administração Pública', 'Direito Administrativo', 8),
    ('Ética no Serviço Público', 'Direito Administrativo', 9),
    ('Noções de Contabilidade', 'Contabilidade', 10),
    ('Contabilidade de Custos', 'Contabilidade', 11),
    ('Contabilidade Pública', 'Contabilidade', 12),
    ('Matemática Financeira', 'Matemática Financeira e Estatística', 13),
    ('Medicina Legal e Criminalística', 'Medicina Legal', 14),
    ('Saúde Pública', 'Legislação do SUS', 15),
    ('Jurisprudência Previdenciária', 'Direito Previdenciário', 16),
    ('Auditoria', 'Controle Interno e Auditoria', 17),
    ('Legislação Estadual de Rondônia', 'Legislação Estadual', 18),
    ('Legislação Estadual de Rondônia', 'História e Geografia de Rondônia', 19),
    ('Legislação Estadual do Pará', 'Legislação Estadual', 20),
    ('Legislação Estadual do Tocantins', 'Legislação Estadual', 21);

-- progresso_topico: o destino pode já existir (o aluno tinha as duas matérias); fica a linha mais avançada.
CREATE TEMP TABLE novo_progresso_topico ON COMMIT DROP AS
SELECT t.id, COALESCE(e.para, p.para || substr(t.chave, strpos(t.chave, '/')), t.chave) AS chave
FROM progresso_topico t
LEFT JOIN chave_exata e ON e.de = t.chave
LEFT JOIN chave_materia p ON p.de = split_part(t.chave, '/', 1);
DELETE FROM progresso_topico WHERE id IN (
    SELECT id FROM (
        SELECT t.id, row_number() OVER (PARTITION BY t.usuario_id, t.edital_id, n.chave ORDER BY CASE t.status WHEN 'ESTUDADO' THEN 0 WHEN 'ESTUDANDO' THEN 1 ELSE 2 END, t.atualizado_em DESC, t.id) AS posicao
        FROM progresso_topico t JOIN novo_progresso_topico n ON n.id = t.id) r
    WHERE posicao > 1);
UPDATE progresso_topico t SET chave = n.chave FROM novo_progresso_topico n WHERE n.id = t.id AND n.chave <> t.chave;

-- revisoes_agendadas: o destino pode já existir (o aluno tinha as duas matérias); fica a linha mais avançada.
CREATE TEMP TABLE novo_revisoes_agendadas ON COMMIT DROP AS
SELECT t.id, COALESCE(e.para, p.para || substr(t.chave, strpos(t.chave, '/')), t.chave) AS chave
FROM revisoes_agendadas t
LEFT JOIN chave_exata e ON e.de = t.chave
LEFT JOIN chave_materia p ON p.de = split_part(t.chave, '/', 1);
DELETE FROM revisoes_agendadas WHERE id IN (
    SELECT id FROM (
        SELECT t.id, row_number() OVER (PARTITION BY t.usuario_id, t.edital_id, n.chave, t.etapa ORDER BY t.feita_em NULLS LAST, t.devida_em, t.id) AS posicao
        FROM revisoes_agendadas t JOIN novo_revisoes_agendadas n ON n.id = t.id) r
    WHERE posicao > 1);
UPDATE revisoes_agendadas t SET chave = n.chave FROM novo_revisoes_agendadas n WHERE n.id = t.id AND n.chave <> t.chave;

-- Plano: matéria que se separou em duas vira duas, com a mesma dificuldade.
INSERT INTO plano_materias (plano_id, materia, dificuldade)
SELECT p.plano_id, m.para, MAX(p.dificuldade)
FROM plano_materias p JOIN materia_nova m ON m.de = p.materia
GROUP BY p.plano_id, m.para
ON CONFLICT (plano_id, materia) DO NOTHING;
DELETE FROM plano_materias WHERE materia IN (SELECT de FROM materia_nova);

-- Sessões de estudo: a matéria segue a chave do tópico; sem chave, vai para a primeira matéria nova.
UPDATE sessoes_estudo s SET chave = e.para FROM chave_exata e WHERE e.de = s.chave;
UPDATE sessoes_estudo s SET chave = p.para || substr(s.chave, strpos(s.chave, '/'))
FROM chave_materia p WHERE p.de = split_part(s.chave, '/', 1);
UPDATE sessoes_estudo s SET materia = (
    SELECT m.para FROM materia_nova m WHERE m.de = s.materia
    ORDER BY (translate(lower(m.para), 'áàâãéêíóôõúç ', 'aaaaeeiooouc-') = split_part(COALESCE(s.chave, ''), '/', 1)) DESC, m.ordem
    LIMIT 1)
WHERE s.materia IN (SELECT de FROM materia_nova);
