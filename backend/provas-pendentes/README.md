# Provas com gabarito ainda não conferido

Em 30/11/2026 a conferência contra os cadernos e gabaritos definitivos da FGV
(`tools/extrair/verificar-antigas.sh`) mostrou que a importação antiga trazia o gabarito errado em
boa parte das provas (ex.: TJ-TO 2022, 69 de 78; ALE-AM Analista de Controle, 43 de 47) — quase
sempre por usar a seção de outro TIPO de caderno.

Estas questões ficaram FORA do banco porque não foi possível conferi-las ainda:

- SEFAZ-AM 2022 Assistente Administrativo — o caderno tem 10 questões que o parser não separa;
- TJ-RR 2024 Analista (Apoio à Gestão) — o caderno não está mais na página da FGV;
- DPE-RO Analista (Administração) — não é a mesma edição do caderno disponível (2025);
- SEDUC-TO 2023 Professor e SEDUC-AM 2014 Assistente Técnico — sem caderno localizado.

Para devolver ao banco: conferir com `tools/extrair/conferir-gabarito.mjs` e anexar com
`tools/extrair/anexar-lote.mjs`.
