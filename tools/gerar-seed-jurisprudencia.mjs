// Gera backend/src/main/resources/seed-jurisprudencia.json a partir do dataset de
// jurisprudencia dos tribunais superiores (sumulas, teses de repercussao geral e de
// repetitivos, orientacoes jurisprudenciais e teses de IRR, extraidas das fontes
// oficiais de STF, STJ, TST, TSE e STM).
//
//   node tools/gerar-seed-jurisprudencia.mjs [dataset.json] [saida.json]
//
// Sem argumentos, le o dataset em
//   ~/workspace/goals/material-de-jurisprud-ncia-dos-tribunais-superiores-para-o-qb-concurso/files/jurisprudencia-tribunais-superiores.json
// e grava o seed no lugar de sempre. O seed e' gerado: nao editar a mao. Quem importa
// no boot e' o JurisprudenciaSeeder, idempotente pela chave (tribunal, tipo, numeroTema).
//
// O dataset usa snake_case (numero_tema, data_aprovacao_publicacao, fonte_url); o seed
// usa os nomes camelCase do JurisprudenciaPayload. Os valores sao preservados como
// vieram da fonte (situacao e data nao sao normalizadas); campo opcional vazio vira null.

import { readFileSync, writeFileSync } from 'node:fs';
import { homedir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { curar } from './jurisprudencia-cobrada.mjs';

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..');
const entradaPadrao = join(
  homedir(),
  'workspace/goals/material-de-jurisprud-ncia-dos-tribunais-superiores-para-o-qb-concurso/files/jurisprudencia-tribunais-superiores.json',
);
const saidaPadrao = join(raiz, 'backend/src/main/resources/seed-jurisprudencia.json');

const entrada = process.argv[2] ?? entradaPadrao;
const saida = process.argv[3] ?? saidaPadrao;

const dataset = JSON.parse(readFileSync(entrada, 'utf8'));
if (!Array.isArray(dataset)) {
  console.error(`Dataset invalido: esperado um array em ${entrada}`);
  process.exit(1);
}

// Campo opcional vazio/ausente vira null; o resto fica como veio.
const opcional = (valor) =>
  valor === undefined || valor === null || String(valor).trim() === '' ? null : valor;

const vistos = new Set();
const seed = [];
const problemas = [];
dataset.forEach((registro, i) => {
  const tribunal = opcional(registro.tribunal);
  const tipo = opcional(registro.tipo);
  const numeroTema = opcional(registro.numero_tema);
  const enunciado = opcional(registro.enunciado);
  if (!tribunal || !tipo || numeroTema === null || !enunciado) {
    problemas.push(`#${i + 1}: tribunal/tipo/numero_tema/enunciado obrigatorio`);
    return;
  }
  const chave = `${tribunal}|${tipo}|${numeroTema}`;
  if (vistos.has(chave)) {
    problemas.push(`#${i + 1}: chave duplicada ${chave}`);
    return;
  }
  vistos.add(chave);
  seed.push(curar({
    tribunal,
    tipo,
    numeroTema: String(numeroTema),
    materia: opcional(registro.materia),
    enunciado,
    situacao: opcional(registro.situacao),
    dataAprovacaoPublicacao: opcional(registro.data_aprovacao_publicacao),
    fonteUrl: opcional(registro.fonte_url),
    observacoes: opcional(registro.observacoes),
  }));
});

if (problemas.length > 0) {
  console.error(`Dataset com ${problemas.length} problema(s); seed NAO gravado:`);
  problemas.slice(0, 20).forEach((p) => console.error(`  ${p}`));
  process.exit(1);
}

writeFileSync(saida, `${JSON.stringify(seed, null, 2)}\n`, 'utf8');

const contar = (campo) => {
  const mapa = new Map();
  seed.forEach((r) => mapa.set(r[campo], (mapa.get(r[campo]) ?? 0) + 1));
  return [...mapa.entries()].sort((a, b) => b[1] - a[1])
    .map(([valor, total]) => `${valor}=${total}`).join(', ');
};
console.log(`${seed.length} registros gravados em ${saida}`);
console.log(`  tribunais: ${contar('tribunal')}`);
console.log(`  tipos: ${contar('tipo')}`);
