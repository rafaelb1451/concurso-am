package com.concurso.repo;

import com.concurso.domain.PlanoMateria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlanoMateriaRepository extends JpaRepository<PlanoMateria, Long> {

    List<PlanoMateria> findByPlanoId(Long planoId);

    void deleteByPlanoId(Long planoId);
}
