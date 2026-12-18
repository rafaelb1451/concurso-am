--
-- Aba de jurisprudencia: so' o que e' vigente e dos assuntos mais cobrados em concurso,
-- separado por ano de aprovacao/publicacao. O seed marca (mais_cobrada, ano); a consulta do
-- aluno so' devolve mais_cobrada = true. O restante fica na tabela, fora da tela.
--

ALTER TABLE public.jurisprudencias ADD COLUMN mais_cobrada boolean DEFAULT false NOT NULL;

ALTER TABLE public.jurisprudencias ADD COLUMN ano integer;

CREATE INDEX idx_jurisprudencias_cobrada_ano ON public.jurisprudencias USING btree (mais_cobrada, ano);
