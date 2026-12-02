package com.concurso.repo;

import com.concurso.domain.Edital;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EditalRepository extends JpaRepository<Edital, Long> {

    Optional<Edital> findByCertame(String certame);

    List<Edital> findAllByOrderByTituloAsc();

    /** Editais com inscricao terminando no intervalo (lembrete de prazo). */
    List<Edital> findByInscricoesFimBetween(LocalDate de, LocalDate ate);
}
