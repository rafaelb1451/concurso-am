package com.concurso.repo;

import com.concurso.domain.DiscursivaCriterio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DiscursivaCriterioRepository extends JpaRepository<DiscursivaCriterio, Long> {

    List<DiscursivaCriterio> findByTemaIdOrderByOrdemAsc(Long temaId);

    List<DiscursivaCriterio> findByTemaIdInOrderByTemaIdAscOrdemAsc(Collection<Long> temaIds);
}
