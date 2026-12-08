package com.crm.backend.modules.module03_lead_management.repository;

import com.crm.backend.modules.module03_lead_management.entity.LeadSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeadSourceRepository extends JpaRepository<LeadSource, Long> {

    Optional<LeadSource> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<LeadSource> findByIsActiveTrueOrderByNameAsc();

    List<LeadSource> findAllByOrderByNameAsc();
}