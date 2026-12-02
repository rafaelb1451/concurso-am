package com.concurso.service.planejamento;

import com.concurso.service.planejamento.MotorCronograma.Dia;
import com.concurso.service.planejamento.MotorCronograma.Entrada;
import com.concurso.service.planejamento.MotorCronograma.RevisaoPendente;
import com.concurso.service.planejamento.MotorCronograma.Tarefa;
import com.concurso.service.planejamento.MotorCronograma.Tipo;
import com.concurso.service.planejamento.MotorCronograma.TopicoPendente;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotorCronogramaTest {

    /** 2026-12-07 e' uma segunda-feira. */
    private static final LocalDate SEGUNDA = LocalDate.of(2026, 12, 7);

    private static List<TopicoPendente> topicos(String materia, int n) {
        List<TopicoPendente> l = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            l.add(new TopicoPendente(materia.toLowerCase() + "/t" + i, materia, materia + " " + i, "Assunto " + i, 40));
        }
        return l;
    }

    private static Map<String, Double> pesos(Object... pares) {
        Map<String, Double> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put((String) pares[i], ((Number) pares[i + 1]).doubleValue());
        }
        return m;
    }

    @Test
    void respeitaOsMinutosDeCadaDiaEDiaSemTempoFicaVazio() {
        List<TopicoPendente> pendentes = new ArrayList<>(topicos("Português", 20));
        pendentes.addAll(topicos("Penal", 20));
        int[] semana = {120, 60, 0, 90, 60, 180, 0};
        List<Dia> dias = MotorCronograma.gerar(new Entrada(semana, 60, pendentes, List.of(), SEGUNDA, 7, 0, null),
                new MotorCronograma.RodizioPonderado(pesos("Português", 1, "Penal", 1)));
        for (int i = 0; i < 7; i++) {
            assertTrue(dias.get(i).minutosPlanejados() <= semana[i], "dia " + i + " passou do tempo");
        }
        assertTrue(dias.get(2).tarefas().isEmpty(), "quarta sem tempo");
        assertTrue(dias.get(6).tarefas().isEmpty(), "domingo sem tempo");
        assertEquals(120, dias.get(0).minutosPlanejados());
    }

    @Test
    void blocoTemTeoriaEQuestoesDoMesmoTopico() {
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {60, 0, 0, 0, 0, 0, 0}, 60,
                topicos("Penal", 3), List.of(), SEGUNDA, 1, 0, null),
                new MotorCronograma.RodizioPonderado(pesos("Penal", 1)));
        List<Tarefa> t = dias.get(0).tarefas();
        assertEquals(2, t.size());
        assertEquals(Tipo.TEORIA, t.get(0).tipo());
        assertEquals(Tipo.QUESTOES, t.get(1).tipo());
        assertEquals(t.get(0).chave(), t.get(1).chave());
        assertEquals(60, t.get(0).minutos() + t.get(1).minutos());
        assertTrue(t.get(1).questoes() >= 5);
    }

    @Test
    void materiaMaisPesadaRecebeMaisBlocosSemRepetirEmSequencia() {
        List<TopicoPendente> pendentes = new ArrayList<>(topicos("Constitucional", 30));
        pendentes.addAll(topicos("Informática", 30));
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {240, 240, 240, 240, 240, 0, 0}, 60,
                pendentes, List.of(), SEGUNDA, 5, 0, null),
                new MotorCronograma.RodizioPonderado(pesos("Constitucional", 3, "Informática", 1)));
        long constit = 0;
        long info = 0;
        String anterior = null;
        int repeticoes = 0;
        for (Dia d : dias) {
            for (Tarefa t : d.tarefas()) {
                if (t.tipo() != Tipo.TEORIA) {
                    continue;
                }
                if ("Constitucional".equals(t.materia())) constit++; else info++;
                if (t.materia().equals(anterior)) repeticoes++;
                anterior = t.materia();
            }
        }
        assertTrue(constit > 2 * info, "peso 3 deveria render bem mais blocos: " + constit + " x " + info);
        assertTrue(info > 0, "a materia leve nao some do cronograma");
        assertTrue(repeticoes < constit, "o rodizio intercala as materias");
    }

    @Test
    void revisoesVencidasEntramPrimeiroLimitadasA40PorCento() {
        List<RevisaoPendente> rev = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            rev.add(new RevisaoPendente((long) i, "penal/t" + i, "Penal", "Penal " + i, "Assunto", 7, SEGUNDA.minusDays(1)));
        }
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {150, 150, 0, 0, 0, 0, 0}, 60,
                topicos("Penal", 5), rev, SEGUNDA, 2, 0, null),
                new MotorCronograma.RodizioPonderado(pesos("Penal", 1)));
        List<Tarefa> hoje = dias.get(0).tarefas();
        assertEquals(Tipo.REVISAO, hoje.get(0).tipo());
        long revisoes = hoje.stream().filter(t -> t.tipo() == Tipo.REVISAO).count();
        assertEquals(4, revisoes, "40% de 150 min = 60 min = 4 revisoes de 15");
        assertTrue(hoje.stream().anyMatch(t -> t.tipo() == Tipo.TEORIA), "sobra tempo para conteudo novo");
        assertEquals(4, dias.get(1).tarefas().stream().filter(t -> t.tipo() == Tipo.REVISAO).count(),
                "o restante vai para o dia seguinte");
    }

    @Test
    void estudarHojeAgendaRevisaoDeAmanhaNaSimulacao() {
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {60, 60, 60, 60, 60, 60, 60}, 60,
                topicos("Penal", 10), List.of(), SEGUNDA, 2, 0, null),
                new MotorCronograma.RodizioPonderado(pesos("Penal", 1)));
        String estudadoHoje = dias.get(0).tarefas().get(0).chave();
        Tarefa primeiraDeAmanha = dias.get(1).tarefas().get(0);
        assertEquals(Tipo.REVISAO, primeiraDeAmanha.tipo());
        assertEquals(estudadoHoje, primeiraDeAmanha.chave());
        assertNull(primeiraDeAmanha.revisaoId(), "revisao simulada nao tem id");
    }

    @Test
    void minutosJaFeitosHojeSaoDescontadosEUltimaMateriaNaoRepete() {
        List<TopicoPendente> pendentes = new ArrayList<>(topicos("Penal", 5));
        pendentes.addAll(topicos("Português", 5));
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {120, 0, 0, 0, 0, 0, 0}, 60,
                pendentes, List.of(), SEGUNDA, 1, 60, "Penal"),
                new MotorCronograma.RodizioPonderado(pesos("Penal", 3, "Português", 1)));
        assertEquals(60, dias.get(0).minutosPlanejados());
        assertEquals("Português", dias.get(0).tarefas().get(0).materia());
    }

    @Test
    void edital_concluido_vira_questoes_mistas() {
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {120, 0, 0, 0, 0, 0, 0}, 60,
                topicos("Penal", 1), List.of(), SEGUNDA, 1, 0, null),
                new MotorCronograma.RodizioPonderado(pesos("Penal", 1)));
        Tarefa ultima = dias.get(0).tarefas().get(dias.get(0).tarefas().size() - 1);
        assertEquals(Tipo.QUESTOES, ultima.tipo());
        assertNull(ultima.chave());
    }

    @Test
    void cicloSegueASequenciaIndependenteDoDiaDaSemana() {
        Map<String, Double> p = pesos("A", 2, "B", 1, "C", 1);
        List<String> seq = MotorCronograma.Ciclo.montar(p);
        assertEquals(4, seq.size(), "A ocupa 2 blocos, B e C um cada");
        assertEquals(2, seq.stream().filter("A"::equals).count());
        for (int i = 1; i < seq.size(); i++) {
            assertNotEquals(seq.get(i - 1), seq.get(i), "o ciclo intercala materias");
        }
        List<TopicoPendente> pendentes = new ArrayList<>(topicos("A", 10));
        pendentes.addAll(topicos("B", 10));
        pendentes.addAll(topicos("C", 10));
        // segunda sem tempo: a sequencia nao "pula" a materia da segunda, ela so' continua na terca
        List<Dia> dias = MotorCronograma.gerar(new Entrada(new int[] {0, 60, 60, 0, 0, 0, 0}, 60,
                pendentes, List.of(), SEGUNDA, 3, 0, null), new MotorCronograma.Ciclo(seq, 1));
        assertTrue(dias.get(0).tarefas().isEmpty());
        assertEquals(seq.get(1), dias.get(1).tarefas().get(0).materia());
        assertFalse(dias.get(2).tarefas().isEmpty());
        assertEquals(seq.get(2), dias.get(2).tarefas().stream().filter(t -> t.tipo() == Tipo.TEORIA)
                .findFirst().orElseThrow().materia());
    }

    @Test
    void entradaInvalidaERecusada() {
        assertThrows(IllegalArgumentException.class, () -> new Entrada(new int[6], 60, List.of(), List.of(),
                SEGUNDA, 7, 0, null));
        assertThrows(IllegalArgumentException.class, () -> new Entrada(new int[7], 60, List.of(), List.of(),
                SEGUNDA, 0, 0, null));
    }

    @Test
    void sequenciaDeDiasContaAteOntem() {
        LocalDate hoje = SEGUNDA;
        TreeSet<LocalDate> dias = new TreeSet<>(List.of(hoje.minusDays(1), hoje.minusDays(2), hoje.minusDays(3),
                hoje.minusDays(10), hoje.minusDays(11), hoje.minusDays(12), hoje.minusDays(13)));
        int[] s = EstatisticasEstudoService.sequencias(dias, hoje);
        assertEquals(3, s[0]);
        assertEquals(4, s[1]);
    }

    @Test
    void chaveDeTopicoEstavelEValidada() {
        assertEquals("direito-penal/crimes-contra-a-vida", ChaveTopico.de("Direito Penal", "Crimes contra a vida"));
        assertTrue(ChaveTopico.valida("direito-penal/crimes-contra-a-vida"));
        assertFalse(ChaveTopico.valida("x'; drop table"));
        assertFalse(ChaveTopico.valida(null));
    }

    @Test
    void pesoDaMateriaPelaFatiaDoCertame() {
        assertEquals(3, EditalTopicosSync.peso(25, 100));
        assertEquals(2, EditalTopicosSync.peso(10, 100));
        assertEquals(1, EditalTopicosSync.peso(5, 100));
        assertEquals(1, EditalTopicosSync.peso(5, 0));
    }
}
