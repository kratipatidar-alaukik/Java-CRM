package com.crm.backend.modules.module14_quotation_invoice.repository;

import com.crm.backend.modules.module14_quotation_invoice.entity.QuotationItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuotationItemRepository extends JpaRepository<QuotationItem, Long> {

    List<QuotationItem> findByQuotationIdOrderByIdAsc(Long quotationId);
}