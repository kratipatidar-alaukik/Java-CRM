package com.crm.backend.modules.module03_lead_management.repository;

import com.crm.backend.modules.module03_lead_management.entity.LeadAssignmentHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LeadAssignmentHistoryRepository extends JpaRepository<LeadAssignmentHistory, Long> {

    @Query("""
            SELECT h FROM LeadAssignmentHistory h
            LEFT JOIN FETCH h.fromUser
            JOIN FETCH h.toUser
            JOIN FETCH h.assignedBy
            WHERE h.lead.id = :leadId
            ORDER BY h.assignedAt DESC
            """)
    List<LeadAssignmentHistory> findByLeadIdWithUsersOrderByAssignedAtDesc(@Param("leadId") Long leadId);
}