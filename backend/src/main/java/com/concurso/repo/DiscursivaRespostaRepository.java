package com.concurso.repo;

import com.concurso.domain.DiscursivaResposta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface DiscursivaRespostaRepository extends JpaRepository<DiscursivaResposta, Long> {

    /** Sempre filtrado pelo dono: é o que impede um aluno de ler a resposta de outro. */
    Optional<DiscursivaResposta> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<DiscursivaResposta> findByUsuarioIdOrderByIdAsc(Long usuarioId);

    Optional<DiscursivaResposta> findFirstByUsuarioIdAndTemaIdAndStatusOrderByIdDesc(
            Long usuarioId, Long temaId, String status);

    List<DiscursivaResposta> findByUsuarioIdAndTemaIdOrderByCriadaEmDescIdDesc(Long usuarioId, Long temaId);

    List<DiscursivaResposta> findByUsuarioIdAndStatusOrderByEnviadaEmDescIdDesc(Long usuarioId, String status);

    long countByUsuarioIdAndStatusInAndEnviadaEmGreaterThanEqual(Long usuarioId,
            java.util.Collection<String> status, Instant desde);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM DiscursivaNota n WHERE n.respostaId IN "
            + "(SELECT r.id FROM DiscursivaResposta r WHERE r.usuarioId = :usuarioId)")
    int apagarNotasDoUsuario(@Param("usuarioId") Long usuarioId);

    /** Apaga as respostas do usuário (direito ao esquecimento — LGPD). */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM DiscursivaResposta r WHERE r.usuarioId = :usuarioId")
    int deleteByUsuarioId(@Param("usuarioId") Long usuarioId);
}
