package com.concurso.web;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Contratos HTTP do planejamento de estudos (editais, plano, cronograma, revisoes, estatisticas). */
public final class DtosPlanejamento {

    private DtosPlanejamento() {
    }

    // ---------- editais ----------

    public record EditalResumoView(String certame, String titulo, String orgao, String cargo, String banca,
                                   String area, String escolaridade, String uf, String situacao,
                                   LocalDate inscricoesInicio, LocalDate inscricoesFim, LocalDate dataProva,
                                   Integer vagas, String remuneracao, String linkOficial,
                                   int materias, int topicos, Integer diasParaFimInscricao) {
    }

    public record MaterialLink(String slug, String titulo) {
    }

    public record TopicoView(String chave, String paiChave, String nome, String assunto, int ordem, int questoes, String status,
                             LocalDate estudadoEm, Long respondidas, Long acertos, List<MaterialLink> materiais,
                             LocalDate proximaRevisao) {
    }

    public record MateriaView(String materia, int peso, int totalTopicos, int estudados, int percentual,
                              List<TopicoView> topicos, List<MaterialLink> materiais) {
    }

    public record EditalDetalheView(EditalResumoView edital, int totalTopicos, int estudados, int percentual,
                                    List<MateriaView> materias, boolean planoAtivo) {
    }

    public record ProgressoRequest(String chave, String status) {
    }

    public record ProgressoView(String chave, String status, LocalDate estudadoEm, int revisoesAgendadas) {
    }

    public record EditalAdminRequest(String situacao, LocalDate inscricoesInicio, LocalDate inscricoesFim,
                                     LocalDate dataProva, Integer vagas, String remuneracao, String linkOficial) {
    }

    // ---------- plano e cronograma ----------

    /** minutosSemana: segunda (0) a domingo (6). dificuldades: materia -> 1 (facil) a 3 (dificil). */
    public record PlanoRequest(String certame, String modo, List<Integer> minutosSemana, Integer blocoMinutos,
                               Map<String, Integer> dificuldades, Boolean lembreteEmail) {
    }

    public record PlanoView(String certame, String tituloEdital, String modo, List<Integer> minutosSemana,
                            int blocoMinutos, Map<String, Integer> dificuldades, boolean lembreteEmail,
                            int minutosSemanais, List<String> ciclo, int cicloPosicao) {
    }

    public record TarefaView(String id, String tipo, String materia, String chave, String assunto, String titulo, int minutos,
                             int questoes, Long revisaoId, boolean concluida) {
    }

    public record DiaView(LocalDate data, int minutosDisponiveis, int minutosPlanejados, List<TarefaView> tarefas) {
    }

    public record CronogramaView(PlanoView plano, List<DiaView> dias, int topicosPendentes, LocalDate previsaoConclusao) {
    }

    public record HojeView(PlanoView plano, LocalDate data, int minutosDisponiveis, int minutosFeitos,
                           List<TarefaView> tarefas, int revisoesAtrasadas, List<DiaView> proximosDias) {
    }

    public record SessaoRequest(String materia, int duracaoSegundos, String tipo, String chave) {
    }

    // ---------- estatisticas ----------

    public record AvancoMateria(String materia, int topicos, int estudados, int percentual,
                                long respondidas, long acertos, Integer aproveitamento) {
    }

    public record TopicoDesempenho(String materia, String nome, long respondidas, long acertos, int aproveitamento) {
    }

    public record DiaConstancia(LocalDate data, int minutos, int questoes) {
    }

    public record EstatisticasView(String certame, int totalTopicos, int estudados, int percentual,
                                   List<AvancoMateria> materias, List<TopicoDesempenho> fortes,
                                   List<TopicoDesempenho> fracos, int sequenciaDias, int melhorSequencia,
                                   long minutosTotais, int minutosSemana, int metaSemanalMinutos,
                                   Map<String, Long> minutosPorTipo, List<DiaConstancia> ultimos28Dias,
                                   int revisoesFeitas, int revisoesPendentes) {
    }
}
