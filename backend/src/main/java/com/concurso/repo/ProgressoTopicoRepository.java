package com.concurso.repo;

import com.concurso.domain.ProgressoTopico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgressoTopicoRepository extends JpaRepository<ProgressoTopico, Long> {

    List<ProgressoTopico> findByUsuarioIdAndEditalId(Long usuarioId, Long editalId);

    Optional<ProgressoTopico> findByUsuarioIdAndEditalIdAndChave(Long usuarioId, Long editalId, String chave);

    List<ProgressoTopico> findByUsuarioId(Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}
