package com.concurso.repo;

import com.concurso.domain.PlanoEstudo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlanoEstudoRepository extends JpaRepository<PlanoEstudo, Long> {

    Optional<PlanoEstudo> findByUsuarioId(Long usuarioId);

    List<PlanoEstudo> findByLembreteEmailTrue();

    List<PlanoEstudo> findByEditalId(Long editalId);

    void deleteByUsuarioId(Long usuarioId);
}
