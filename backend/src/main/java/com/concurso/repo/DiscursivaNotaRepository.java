package com.concurso.repo;

import com.concurso.domain.DiscursivaNota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface DiscursivaNotaRepository extends JpaRepository<DiscursivaNota, Long> {

    List<DiscursivaNota> findByRespostaId(Long respostaId);

    List<DiscursivaNota> findByRespostaIdIn(Collection<Long> respostaIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM DiscursivaNota n WHERE n.respostaId = :respostaId")
    int deleteByRespostaId(@Param("respostaId") Long respostaId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM DiscursivaNota n WHERE n.criterioId = :criterioId")
    int deleteByCriterioId(@Param("criterioId") Long criterioId);
}
