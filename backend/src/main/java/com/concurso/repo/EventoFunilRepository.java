package com.concurso.repo;

import com.concurso.domain.EventoFunil;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface EventoFunilRepository extends JpaRepository<EventoFunil, Long> {

    /** Visitantes distintos por tipo de evento desde {@code desde}: linhas [tipo, quantidade]. */
    @Query("select e.tipo, count(distinct e.visitante) from EventoFunil e where e.criadoEm >= :desde group by e.tipo")
    List<Object[]> visitantesPorTipo(@Param("desde") Instant desde);

    /** Visitantes distintos por origem da sessão e etapa: [origem, tipo, quantidade]. Só agregados. */
    @Query("select coalesce(e.origem, 'direto'), e.tipo, count(distinct e.visitante) from EventoFunil e "
            + "where e.criadoEm >= :desde group by coalesce(e.origem, 'direto'), e.tipo")
    List<Object[]> visitantesPorOrigemETipo(@Param("desde") Instant desde);

    @Query("select count(u) from Usuario u where u.criadaEm >= :desde")
    long cadastrosDesde(@Param("desde") Instant desde);

    /** Checkouts que chegaram ao gateway (assinatura criada); concessão manual não conta. */
    @Query("select count(a) from Assinatura a where a.criadaEm >= :desde and a.gateway <> 'manual'")
    long checkoutsDesde(@Param("desde") Instant desde);

    /** Alunos distintos com pagamento confirmado pelo webhook no período. */
    @Query("select count(distinct p.usuarioId) from EventoPagamento p "
            + "where p.processadoEm >= :desde and p.tipo in :tipos and p.usuarioId is not null")
    long pagantesDesde(@Param("desde") Instant desde, @Param("tipos") Collection<String> tipos);

    @Modifying
    @Query("delete from EventoFunil e where e.criadoEm < :limite")
    int apagarAntesDe(@Param("limite") Instant limite);
}
