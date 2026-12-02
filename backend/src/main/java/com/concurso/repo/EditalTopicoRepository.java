package com.concurso.repo;

import com.concurso.domain.EditalTopico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EditalTopicoRepository extends JpaRepository<EditalTopico, Long> {

    List<EditalTopico> findByEditalIdOrderByOrdemAsc(Long editalId);

    List<EditalTopico> findByEditalIdAndAtivoTrueOrderByOrdemAsc(Long editalId);
}
