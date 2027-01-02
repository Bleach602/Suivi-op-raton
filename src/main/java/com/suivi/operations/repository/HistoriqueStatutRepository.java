package com.suivi.operations.repository;

import com.suivi.operations.model.HistoriqueStatut;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoriqueStatutRepository extends JpaRepository<HistoriqueStatut, Long> {

    List<HistoriqueStatut> findByOperationIdOrderByDateChangementDesc(Long operationId);

    @EntityGraph(attributePaths = {"operation", "modifiePar"})
    Page<HistoriqueStatut> findAllByOrderByDateChangementDesc(Pageable pageable);
}
