package com.suivi.operations.repository;

import com.suivi.operations.model.Operation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OperationRepository extends JpaRepository<Operation, Long> {

    Optional<Operation> findByCodeSuivi(String codeSuivi);

    boolean existsByCodeSuivi(String codeSuivi);

    Page<Operation> findAllByOrderByDateCreationDesc(Pageable pageable);
}
