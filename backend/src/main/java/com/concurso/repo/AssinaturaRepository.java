package com.concurso.repo;

import com.concurso.domain.Assinatura;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Long> {

    Optional<Assinatura> findFirstByUsuarioIdOrderByCriadaEmDesc(Long usuarioId);

    /** Todas as assinaturas do usuario, da mais recente para a mais antiga. */
    java.util.List<Assinatura> findByUsuarioIdOrderByCriadaEmDesc(Long usuarioId);

    Optional<Assinatura> findByGatewayAndGatewaySubscriptionId(String gateway, String gatewaySubscriptionId);

    Optional<Assinatura> findByGatewayAndGatewayCheckoutId(String gateway, String gatewayCheckoutId);

    /** Checkouts pagos (não manuais) que ficaram pendentes na janela e ainda não foram lembrados. */
    @org.springframework.data.jpa.repository.Query("select a from Assinatura a where a.status = "
            + "com.concurso.domain.StatusAssinatura.PENDENTE and a.gateway <> 'manual' "
            + "and a.lembreteCheckoutEm is null and a.criadaEm between :desde and :ate order by a.criadaEm")
    java.util.List<Assinatura> pendentesSemLembrete(
            @org.springframework.data.repository.query.Param("desde") java.time.Instant desde,
            @org.springframework.data.repository.query.Param("ate") java.time.Instant ate);

    void deleteByUsuarioId(Long usuarioId);

    long countByStatus(com.concurso.domain.StatusAssinatura status);

    /** Assinaturas por plano e status (para o resumo do admin); exclui as concedidas manualmente. */
    @org.springframework.data.jpa.repository.Query(
            "select a.planoId, a.status, count(a) from Assinatura a "
                    + "where a.gateway <> 'manual' or a.gateway is null group by a.planoId, a.status")
    java.util.List<Object[]> contagemPagas();

    long countByCriadaEmAfterAndStatusIn(java.time.Instant desde,
            java.util.Collection<com.concurso.domain.StatusAssinatura> status);
}
