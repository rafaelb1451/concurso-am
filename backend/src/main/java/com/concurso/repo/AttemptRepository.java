package com.concurso.repo;

import com.concurso.domain.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    long countByAcertouTrue();

    /** Respostas do aluno a partir de um instante (limite diario do FREE). */
    long countByUsuarioIdAndCriadaEmGreaterThanEqual(Long usuarioId, java.time.Instant desde);

    @Query(value = """
            SELECT q.materia AS materia, COUNT(a.id) AS respondidas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos
            FROM attempts a
            JOIN questions q ON q.id = a.question_id
            WHERE a.usuario_id = :usuarioId
              AND (:concurso IS NULL OR :concurso = '' OR UPPER(:concurso) = 'TODOS'
                OR EXISTS (
                    SELECT 1
                    FROM question_concursos qc
                    WHERE qc.question_id = q.id AND qc.concurso = :concurso
                ))
              AND (:banca IS NULL OR :banca = '' OR UPPER(q.banca) = UPPER(:banca))
            GROUP BY q.materia
            ORDER BY COUNT(a.id) DESC
            """, nativeQuery = true)
    List<MateriaStats> findMateriaStats(@Param("usuarioId") Long usuarioId,
                                        @Param("concurso") String concurso,
                                        @Param("banca") String banca);

    /** Desempenho somando todos os certames do escopo do plano. */
    @Query(value = """
            SELECT q.materia AS materia, COUNT(a.id) AS respondidas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos
            FROM attempts a
            JOIN questions q ON q.id = a.question_id
            WHERE a.usuario_id = :usuarioId
              AND EXISTS (
                  SELECT 1
                  FROM question_concursos qc
                  WHERE qc.question_id = q.id AND qc.concurso IN (:escopos)
              )
              AND (:banca IS NULL OR :banca = '' OR UPPER(q.banca) = UPPER(:banca))
            GROUP BY q.materia
            ORDER BY COUNT(a.id) DESC
            """, nativeQuery = true)
    List<MateriaStats> findMateriaStatsPorEscopo(@Param("usuarioId") Long usuarioId,
                                                 @Param("escopos") Collection<String> escopos,
                                                 @Param("banca") String banca);

    /** Serie diaria de respostas do usuario (para o grafico de evolucao). */
    @Query(value = """
            SELECT CAST(a.criada_em AS DATE) AS dia, COUNT(a.id) AS respondidas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos
            FROM attempts a
            JOIN questions q ON q.id = a.question_id
            WHERE a.usuario_id = :usuarioId
              AND a.criada_em >= :inicio
              AND (:materia IS NULL OR :materia = '' OR q.materia = :materia)
              AND (:concurso IS NULL OR :concurso = '' OR UPPER(:concurso) = 'TODOS'
                OR EXISTS (
                    SELECT 1
                    FROM question_concursos qc
                    WHERE qc.question_id = q.id AND qc.concurso = :concurso
                ))
              AND (:banca IS NULL OR :banca = '' OR UPPER(q.banca) = UPPER(:banca))
            GROUP BY CAST(a.criada_em AS DATE)
            ORDER BY CAST(a.criada_em AS DATE)
            """, nativeQuery = true)
    List<EvolucaoDiaria> findEvolucaoDiaria(@Param("usuarioId") Long usuarioId,
                                            @Param("concurso") String concurso,
                                            @Param("materia") String materia,
                                            @Param("banca") String banca,
                                            @Param("inicio") Instant inicio);

    /** Serie diaria restrita aos certames do plano. */
    @Query(value = """
            SELECT CAST(a.criada_em AS DATE) AS dia, COUNT(a.id) AS respondidas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos
            FROM attempts a
            JOIN questions q ON q.id = a.question_id
            WHERE a.usuario_id = :usuarioId
              AND a.criada_em >= :inicio
              AND (:materia IS NULL OR :materia = '' OR q.materia = :materia)
              AND EXISTS (
                  SELECT 1
                  FROM question_concursos qc
                  WHERE qc.question_id = q.id AND qc.concurso IN (:escopos)
              )
              AND (:banca IS NULL OR :banca = '' OR UPPER(q.banca) = UPPER(:banca))
            GROUP BY CAST(a.criada_em AS DATE)
            ORDER BY CAST(a.criada_em AS DATE)
            """, nativeQuery = true)
    List<EvolucaoDiaria> findEvolucaoDiariaPorEscopo(@Param("usuarioId") Long usuarioId,
                                                     @Param("escopos") Collection<String> escopos,
                                                     @Param("materia") String materia,
                                                     @Param("banca") String banca,
                                                     @Param("inicio") Instant inicio);

    /** Atribui as respostas legadas (sem dono) ao usuario administrador. */
    @Modifying
    @Query("UPDATE Attempt a SET a.usuarioId = :usuarioId WHERE a.usuarioId IS NULL")
    int assignLegacyTo(@Param("usuarioId") Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);

    List<Attempt> findByUsuarioIdOrderByCriadaEmDesc(Long usuarioId);

    interface MateriaStats {
        String getMateria();
        long getRespondidas();
        long getAcertos();
    }

    interface EvolucaoDiaria {
        java.time.LocalDate getDia();
        long getRespondidas();
        long getAcertos();
    }

    /** Acertos por materia e assunto (desempenho por topico do edital). */
    @Query(value = """
            SELECT q.materia AS materia, q.assunto AS assunto, COUNT(a.id) AS respondidas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos
            FROM attempts a
            JOIN questions q ON q.id = a.question_id
            WHERE a.usuario_id = :usuarioId
            GROUP BY q.materia, q.assunto
            """, nativeQuery = true)
    List<AssuntoStats> findAssuntoStats(@Param("usuarioId") Long usuarioId);

    /** Mesmo agrupamento, so' das respostas a partir de um instante (tarefas de questoes do dia). */
    @Query(value = """
            SELECT q.materia AS materia, q.assunto AS assunto, COUNT(a.id) AS respondidas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos
            FROM attempts a
            JOIN questions q ON q.id = a.question_id
            WHERE a.usuario_id = :usuarioId AND a.criada_em >= :desde
            GROUP BY q.materia, q.assunto
            """, nativeQuery = true)
    List<AssuntoStats> findAssuntoStatsDesde(@Param("usuarioId") Long usuarioId, @Param("desde") Instant desde);

    interface AssuntoStats {
        String getMateria();
        String getAssunto();
        long getRespondidas();
        long getAcertos();
    }

    /** Respostas desde um instante (constancia: dias com atividade). */
    List<com.concurso.domain.Attempt> findByUsuarioIdAndCriadaEmGreaterThanEqual(Long usuarioId, java.time.Instant desde);

    /**
     * Uma linha por questao respondida pelo aluno: tentativas, acertos, ultima data e o resultado
     * da ultima resposta (que define se a questao esta em "acertei" ou "errei" no modo de revisao).
     */
    @Query(value = """
            SELECT a.question_id AS questionId, COUNT(*) AS tentativas,
                   SUM(CASE WHEN a.acertou = TRUE THEN 1 ELSE 0 END) AS acertos,
                   MAX(a.criada_em) AS ultimaEm,
                   (SELECT a2.acertou FROM attempts a2
                     WHERE a2.usuario_id = :usuarioId AND a2.question_id = a.question_id
                     ORDER BY a2.criada_em DESC, a2.id DESC LIMIT 1) AS ultimaAcertou,
                   (SELECT a3.escolhida FROM attempts a3
                     WHERE a3.usuario_id = :usuarioId AND a3.question_id = a.question_id
                     ORDER BY a3.criada_em DESC, a3.id DESC LIMIT 1) AS ultimaEscolhida
            FROM attempts a
            WHERE a.usuario_id = :usuarioId
            GROUP BY a.question_id
            """, nativeQuery = true)
    List<ResumoQuestao> findResumoPorQuestao(@Param("usuarioId") Long usuarioId);

    interface ResumoQuestao {
        Long getQuestionId();
        long getTentativas();
        long getAcertos();
        Object getUltimaEm();
        Boolean getUltimaAcertou();
        Integer getUltimaEscolhida();
    }

    List<Attempt> findByUsuarioIdAndQuestionIdOrderByCriadaEmDesc(Long usuarioId, Long questionId);
}
