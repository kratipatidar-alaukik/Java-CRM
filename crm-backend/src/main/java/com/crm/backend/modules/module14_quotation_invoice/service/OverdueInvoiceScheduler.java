package com.crm.backend.modules.module14_quotation_invoice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OverdueInvoiceScheduler {

    private final InvoiceService invoiceService;

    @Scheduled(fixedRate = 3_600_000, initialDelay = 120_000)
    public void scanOverdueInvoices() {
        int updated = invoiceService.markOverdueInvoices();
        if (updated > 0) {
            log.info("Marked {} invoice(s) as OVERDUE", updated);
        }
    }
}
