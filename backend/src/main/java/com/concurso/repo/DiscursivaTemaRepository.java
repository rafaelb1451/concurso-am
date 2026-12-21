package com.concurso.repo;

import com.concurso.domain.DiscursivaTema;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiscursivaTemaRepository extends JpaRepository<DiscursivaTema, Long> {

    List<DiscursivaTema> findByAtivoTrueOrderByCertameAscOrdemAscIdAsc();

    Optional<DiscursivaTema> findByCodigo(String codigo);
}
