package com.concurso.repo;

import com.concurso.domain.ComentarioQuestao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ComentarioQuestaoRepository extends JpaRepository<ComentarioQuestao, Long> {

    List<ComentarioQuestao> findTop100ByQuestionIdAndParentIdIsNullOrderByCriadoEmDesc(Long questionId);

    List<ComentarioQuestao> findByParentIdInOrderByCriadoEmAsc(Collection<Long> parentIds);

    List<ComentarioQuestao> findByParentId(Long parentId);

    List<ComentarioQuestao> findByUsuarioId(Long usuarioId);
}
