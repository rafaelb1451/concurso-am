package com.concurso.repo;

import com.concurso.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    // Todas as consultas que SERVEM questoes ao aluno ignoram as inativas (ativa = false): sao
    // questoes tiradas de circulacao pela revisao de qualidade, mantidas so' pelo historico.

    @Query("select q from Question q where q.materia = :materia and q.ativa = true order by q.id")
    List<Question> findByMateriaOrderByIdAsc(@Param("materia") String materia);

    @Query("select q from Question q where q.materia = :materia and q.assunto = :assunto and q.ativa = true order by q.id")
    List<Question> findByMateriaAndAssuntoOrderByIdAsc(@Param("materia") String materia,
                                                       @Param("assunto") String assunto);

    @Query("select q from Question q where q.assunto = :assunto and q.ativa = true order by q.id")
    List<Question> findByAssuntoOrderByIdAsc(@Param("assunto") String assunto);

    List<Question> findByAtivaTrue();

    long countByAtivaFalse();

    /**
     * Busca do admin (inclui inativas). Parametros sempre preenchidos (evita parametro nulo no PostgreSQL):
     * {@code busca} "" = sem filtro; {@code materia} "" = todas; {@code situacao} 0 todas, 1 ativas, 2 inativas.
     */
    @Query("""
            select q from Question q
            where (:situacao = 0 or (:situacao = 1 and q.ativa = true) or (:situacao = 2 and q.ativa = false))
              and (:materia = '' or q.materia = :materia)
              and (:busca = '' or lower(q.enunciado) like concat('%', :busca, '%')
                   or lower(q.assunto) like concat('%', :busca, '%')
                   or lower(q.banca) like concat('%', :busca, '%'))
            order by q.id desc
            """)
    List<Question> buscarAdmin(@Param("busca") String busca, @Param("materia") String materia,
                               @Param("situacao") int situacao,
                               org.springframework.data.domain.Pageable pageable);

    long countByAtivaTrue();

    long countByAtivaTrueAndOrigem(com.concurso.domain.Origem origem);

    @Query("select count(q) from Question q where q.ativa = true and q.explicacao is not null and trim(q.explicacao) <> ''")
    long countComentadasAtivas();

    @Query("select count(distinct q.assunto) from Question q where q.ativa = true")
    long countAssuntosAtivos();

    /** Certames com pelo menos uma questão ativa. */
    @Query(value = """
            SELECT COUNT(DISTINCT qc.concurso)
            FROM question_concursos qc
            JOIN questions q ON q.id = qc.question_id
            WHERE q.ativa = TRUE AND qc.concurso IS NOT NULL AND TRIM(qc.concurso) <> ''
            """, nativeQuery = true)
    long countCertamesAtivos();

    @Query(value = """
            SELECT COUNT(DISTINCT q.id)
            FROM questions q
            WHERE q.ativa = TRUE AND EXISTS (
                SELECT 1
                FROM question_concursos qc
                WHERE qc.question_id = q.id AND qc.concurso = :concurso
            )
            """, nativeQuery = true)
    long countByConcurso(@Param("concurso") String concurso);

    /** Total de questoes distintas que pertencem a pelo menos um dos certames do escopo. */
    @Query(value = """
            SELECT COUNT(DISTINCT q.id)
            FROM questions q
            WHERE q.ativa = TRUE AND EXISTS (
                SELECT 1
                FROM question_concursos qc
                WHERE qc.question_id = q.id AND qc.concurso IN (:escopos)
            )
            """, nativeQuery = true)
    long countByConcursos(@Param("escopos") Collection<String> escopos);

    /** Certames distintos existentes hoje (usado como fallback de assinaturas legadas). */
    @Query(value = """
            SELECT DISTINCT qc.concurso
            FROM question_concursos qc
            WHERE qc.concurso IS NOT NULL AND TRIM(qc.concurso) <> ''
            ORDER BY qc.concurso
            """, nativeQuery = true)
    List<String> findConcursosDistintos();

    /**
     * Certames existentes no banco, com a quantidade de questoes de cada um. A lista deixou de ser
     * fixa no codigo: agrupa a tabela de vinculo, entao um concurso novo aparece sozinho.
     */
    @Query(value = """
            SELECT qc.concurso AS concurso, COUNT(DISTINCT qc.question_id) AS total
            FROM question_concursos qc
            JOIN questions q ON q.id = qc.question_id AND q.ativa = TRUE
            GROUP BY qc.concurso
            ORDER BY COUNT(DISTINCT qc.question_id) DESC, qc.concurso
            """, nativeQuery = true)
    List<ConcursoCount> findConcursoCounts();

    /** Como {@link #findConcursoCounts()}, mas restrito aos certames do plano. */
    @Query(value = """
            SELECT qc.concurso AS concurso, COUNT(DISTINCT qc.question_id) AS total
            FROM question_concursos qc
            JOIN questions q ON q.id = qc.question_id AND q.ativa = TRUE
            WHERE qc.concurso IN (:escopos)
            GROUP BY qc.concurso
            ORDER BY COUNT(DISTINCT qc.question_id) DESC, qc.concurso
            """, nativeQuery = true)
    List<ConcursoCount> findConcursoCountsPorEscopo(@Param("escopos") Collection<String> escopos);

    /** Bancas distintas do banco, da mais cobrada para a menos cobrada. */
    @Query(value = """
            SELECT MIN(TRIM(q.banca)) AS banca, COUNT(*) AS questoes
            FROM questions q
            WHERE q.ativa = TRUE AND q.banca IS NOT NULL AND TRIM(q.banca) <> ''
            GROUP BY UPPER(TRIM(q.banca))
            ORDER BY COUNT(*) DESC, UPPER(TRIM(q.banca))
            """, nativeQuery = true)
    List<BancaCount> findBancaCounts();

    /** Como {@link #findBancaCounts()}, mas restrito aos certames do plano. */
    @Query(value = """
            SELECT MIN(TRIM(q.banca)) AS banca, COUNT(*) AS questoes
            FROM questions q
            WHERE q.ativa = TRUE AND q.banca IS NOT NULL AND TRIM(q.banca) <> ''
              AND EXISTS (
                  SELECT 1
                  FROM question_concursos qc
                  WHERE qc.question_id = q.id AND qc.concurso IN (:escopos)
              )
            GROUP BY UPPER(TRIM(q.banca))
            ORDER BY COUNT(*) DESC, UPPER(TRIM(q.banca))
            """, nativeQuery = true)
    List<BancaCount> findBancaCountsPorEscopo(@Param("escopos") Collection<String> escopos);

    @Query(value = """
            SELECT q.materia AS materia, q.assunto AS assunto, COUNT(*) AS total
            FROM questions q
            WHERE q.ativa = TRUE AND (:concurso IS NULL OR :concurso = '' OR UPPER(:concurso) = 'TODOS'
                OR EXISTS (
                    SELECT 1
                    FROM question_concursos qc
                    WHERE qc.question_id = q.id AND qc.concurso = :concurso
                ))
              AND (:banca IS NULL OR :banca = '' OR UPPER(q.banca) = UPPER(:banca))
            GROUP BY q.materia, q.assunto
            ORDER BY q.materia, q.assunto
            """, nativeQuery = true)
    List<TopicCount> findTopicCounts(@Param("concurso") String concurso,
                                     @Param("banca") String banca);

    /** Topicos somando todos os certames contratados (quando o aluno nao escolhe um so). */
    @Query(value = """
            SELECT q.materia AS materia, q.assunto AS assunto, COUNT(*) AS total
            FROM questions q
            WHERE q.ativa = TRUE AND EXISTS (
                SELECT 1
                FROM question_concursos qc
                WHERE qc.question_id = q.id AND qc.concurso IN (:escopos)
            )
              AND (:banca IS NULL OR :banca = '' OR UPPER(q.banca) = UPPER(:banca))
            GROUP BY q.materia, q.assunto
            ORDER BY q.materia, q.assunto
            """, nativeQuery = true)
    List<TopicCount> findTopicCountsPorEscopo(@Param("escopos") Collection<String> escopos,
                                              @Param("banca") String banca);

    interface TopicCount {
        String getMateria();
        String getAssunto();
        long getTotal();
    }

    interface ConcursoCount {
        String getConcurso();
        long getTotal();
    }

    interface BancaCount {
        String getBanca();
        long getQuestoes();
    }
}
