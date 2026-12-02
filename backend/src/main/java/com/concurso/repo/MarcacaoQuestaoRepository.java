package com.concurso.repo;

import com.concurso.domain.MarcacaoQuestao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MarcacaoQuestaoRepository extends JpaRepository<MarcacaoQuestao, Long> {

    Optional<MarcacaoQuestao> findByUsuarioIdAndQuestionId(Long usuarioId, Long questionId);

    List<MarcacaoQuestao> findByUsuarioIdAndDuvidaTrue(Long usuarioId);

    List<MarcacaoQuestao> findByUsuarioId(Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}
