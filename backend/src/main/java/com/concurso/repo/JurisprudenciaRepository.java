package com.concurso.repo;

import com.concurso.domain.Jurisprudencia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JurisprudenciaRepository extends JpaRepository<Jurisprudencia, Long> {

    /**
     * Lista paginada com filtros exatos (case-insensitive) e busca textual.
     *
     * <p>Parametros sempre preenchidos (evita parametro nulo no PostgreSQL, mesmo padrao de
     * {@code QuestionRepository.buscarAdmin}): {@code ""} = sem filtro. Os valores chegam ja'
     * em minusculas do servico; {@code busca} chega com os curingas de LIKE escapados com
     * {@code !} (ver {@code ESCAPE '!'}).</p>
     *
     * <p>JPQL portavel H2/PostgreSQL: {@code lower()} e {@code like} funcionam sobre
     * {@code TEXT} nos dois bancos, e {@code length()} so' e' aplicado a
     * {@code numero_tema} (varchar) para ordenar 2 antes de 10.</p>
     */
    @Query(value = """
            select j from Jurisprudencia j
            where j.maisCobrada = true
              and (:ano = 0 or j.ano = :ano)
              and (:tribunal = '' or lower(j.tribunal) = :tribunal)
              and (:tipo = '' or lower(j.tipo) = :tipo)
              and (:materia = '' or lower(j.materia) = :materia)
              and (:situacao = '' or lower(j.situacao) = :situacao)
              and (:busca = ''
                   or lower(j.enunciado) like concat('%', :busca, '%') escape '!'
                   or lower(j.numeroTema) like concat('%', :busca, '%') escape '!'
                   or lower(j.materia) like concat('%', :busca, '%') escape '!')
            order by coalesce(j.ano, 0) desc, j.tribunal asc, j.tipo asc, length(j.numeroTema) asc, j.numeroTema asc, j.id asc
            """,
            countQuery = """
            select count(j) from Jurisprudencia j
            where j.maisCobrada = true
              and (:ano = 0 or j.ano = :ano)
              and (:tribunal = '' or lower(j.tribunal) = :tribunal)
              and (:tipo = '' or lower(j.tipo) = :tipo)
              and (:materia = '' or lower(j.materia) = :materia)
              and (:situacao = '' or lower(j.situacao) = :situacao)
              and (:busca = ''
                   or lower(j.enunciado) like concat('%', :busca, '%') escape '!'
                   or lower(j.numeroTema) like concat('%', :busca, '%') escape '!'
                   or lower(j.materia) like concat('%', :busca, '%') escape '!')
            """)
    Page<Jurisprudencia> buscar(@Param("ano") int ano,
                                @Param("tribunal") String tribunal,
                                @Param("tipo") String tipo,
                                @Param("materia") String materia,
                                @Param("situacao") String situacao,
                                @Param("busca") String busca,
                                Pageable pageable);

    // Agregacoes para os filtros da tela: so' valores nao vazios.
    // Cada linha e' [valor (String), total (Long)].

    @Query("""
            select j.tribunal, count(j) from Jurisprudencia j
            where j.maisCobrada = true and j.tribunal is not null and trim(j.tribunal) <> ''
            group by j.tribunal
            order by j.tribunal asc
            """)
    List<Object[]> contarPorTribunal();

    @Query("""
            select j.tipo, count(j) from Jurisprudencia j
            where j.maisCobrada = true and j.tipo is not null and trim(j.tipo) <> ''
            group by j.tipo
            order by j.tipo asc
            """)
    List<Object[]> contarPorTipo();

    @Query("""
            select j.materia, count(j) from Jurisprudencia j
            where j.maisCobrada = true and j.materia is not null and trim(j.materia) <> ''
            group by j.materia
            order by count(j) desc, j.materia asc
            """)
    List<Object[]> contarPorMateria();

    @Query("""
            select j.situacao, count(j) from Jurisprudencia j
            where j.maisCobrada = true and j.situacao is not null and trim(j.situacao) <> ''
            group by j.situacao
            order by count(j) desc, j.situacao asc
            """)
    List<Object[]> contarPorSituacao();

    @Query("""
            select j.ano, count(j) from Jurisprudencia j
            where j.maisCobrada = true and j.ano is not null
            group by j.ano
            order by j.ano desc
            """)
    List<Object[]> contarPorAno();

    long countByMaisCobradaTrue();

    /** So' os ids: a vitrine sorteia em Java, sem depender do random() de cada banco. */
    @Query("select j.id from Jurisprudencia j where j.maisCobrada = true")
    List<Long> idsMaisCobradas();
}
