package com.concurso.repo;

import com.concurso.domain.RevisaoAgendada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RevisaoAgendadaRepository extends JpaRepository<RevisaoAgendada, Long> {

    /** Revisoes ainda nao feitas do edital (todas as datas): o cronograma decide quando encaixar. */
    List<RevisaoAgendada> findByUsuarioIdAndEditalIdAndFeitaEmIsNullOrderByDevidaEmAsc(Long usuarioId, Long editalId);

    List<RevisaoAgendada> findByUsuarioIdAndEditalIdAndChave(Long usuarioId, Long editalId, String chave);

    List<RevisaoAgendada> findByUsuarioIdAndEditalIdAndFeitaEmNotNull(Long usuarioId, Long editalId);

    long countByUsuarioIdAndEditalIdAndFeitaEmIsNullAndDevidaEmLessThanEqual(Long usuarioId, Long editalId, LocalDate ate);

    Optional<RevisaoAgendada> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<RevisaoAgendada> findByUsuarioId(Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}
