package com.crm.backend.modules.module04_contact_management.repository;

import com.crm.backend.modules.module04_contact_management.entity.Contact;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContactRepository extends JpaRepository<Contact, Long> {

    Optional<Contact> findByEmailIgnoreCase(String email);

    Optional<Contact> findFirstByPhone(String phone);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    @Query("""
            SELECT c FROM Contact c
            JOIN FETCH c.owner o
            LEFT JOIN FETCH o.team
            LEFT JOIN FETCH o.manager
            JOIN FETCH c.createdBy
            WHERE c.id = :id
            """)
    Optional<Contact> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                    SELECT c FROM Contact c
                    JOIN FETCH c.owner o
                    LEFT JOIN FETCH o.team t
                    LEFT JOIN FETCH o.manager m
                    JOIN FETCH c.createdBy
                    WHERE (:isArchived IS NULL OR c.isArchived = :isArchived)
                      AND (:companyId IS NULL OR c.companyId = :companyId)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(c.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """,
            countQuery = """
                    SELECT COUNT(c) FROM Contact c
                    JOIN c.owner o
                    LEFT JOIN o.team t
                    LEFT JOIN o.manager m
                    WHERE (:isArchived IS NULL OR c.isArchived = :isArchived)
                      AND (:companyId IS NULL OR c.companyId = :companyId)
                      AND (:ownerId IS NULL OR o.id = :ownerId)
                      AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
                      AND (:search IS NULL
                           OR LOWER(c.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(c.email) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(COALESCE(c.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%')))
                    """
    )
    Page<Contact> searchContacts(
            @Param("search") String search,
            @Param("companyId") Long companyId,
            @Param("isArchived") Boolean isArchived,
            @Param("ownerId") Long ownerId,
            @Param("teamLeadScopeId") Long teamLeadScopeId,
            Pageable pageable
    );

    @Query("""
            SELECT c FROM Contact c
            JOIN FETCH c.owner o
            LEFT JOIN FETCH o.team t
            LEFT JOIN FETCH o.manager m
            WHERE c.isArchived = false
              AND (:ownerId IS NULL OR o.id = :ownerId)
              AND (:teamLeadScopeId IS NULL OR o.id = :teamLeadScopeId OR m.id = :teamLeadScopeId OR t.teamLead.id = :teamLeadScopeId)
            ORDER BY c.firstName ASC, c.lastName ASC
            """)
    List<Contact> findActiveForDropdown(
            @Param("ownerId") Long ownerId,
            @Param("teamLeadScopeId") Long teamLeadScopeId
    );
}