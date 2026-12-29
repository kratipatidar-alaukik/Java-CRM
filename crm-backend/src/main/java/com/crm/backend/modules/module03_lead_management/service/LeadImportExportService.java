package com.crm.backend.modules.module03_lead_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module01_auth_user_management.entity.RoleName;
import com.crm.backend.modules.module01_auth_user_management.entity.User;
import com.crm.backend.modules.module01_auth_user_management.repository.UserRepository;
import com.crm.backend.modules.module01_auth_user_management.service.AuditLogService;
import com.crm.backend.modules.module03_lead_management.dto.LeadImportResponse;
import com.crm.backend.modules.module03_lead_management.entity.Lead;
import com.crm.backend.modules.module03_lead_management.entity.LeadPriority;
import com.crm.backend.modules.module03_lead_management.entity.LeadSource;
import com.crm.backend.modules.module03_lead_management.entity.LeadStatus;
import com.crm.backend.modules.module03_lead_management.repository.LeadRepository;
import com.crm.backend.modules.module03_lead_management.repository.LeadSourceRepository;
import com.crm.backend.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeadImportExportService {

    private final LeadRepository leadRepository;
    private final LeadSourceRepository leadSourceRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    /**
     * Expected CSV header:
     * firstName,lastName,email,phone,companyName,jobTitle,sourceName,priority,notes
     */
    @Transactional
    public LeadImportResponse importCsv(MultipartFile file, CustomUserDetails actor, String ipAddress) {
        if (file == null || file.isEmpty()) {
            throw CrmException.badRequest("CSV file must not be empty");
        }

        User actorUser = userRepository.findById(actor.getId())
                .orElseThrow(() -> CrmException.notFound("Authenticated user not found"));

        int totalRows = 0;
        int importedCount = 0;
        int skippedDuplicateCount = 0;
        int failedCount = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            String line;
            boolean isHeader = true;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                if (isHeader) {
                    isHeader = false;
                    continue;
                }

                totalRows++;
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 2) {
                    failedCount++;
                    errors.add("Row " + lineNumber + ": firstName and lastName are required");
                    continue;
                }

                String firstName = col(cols, 0);
                String lastName = col(cols, 1);
                String email = col(cols, 2);
                String phone = col(cols, 3);
                String companyName = col(cols, 4);
                String jobTitle = col(cols, 5);
                String sourceName = col(cols, 6);
                String priorityStr = col(cols, 7);
                String notes = col(cols, 8);

                if (firstName == null || lastName == null) {
                    failedCount++;
                    errors.add("Row " + lineNumber + ": firstName and lastName cannot be blank");
                    continue;
                }

                String normalizedEmail = email != null ? email.toLowerCase() : null;
                if ((normalizedEmail != null && leadRepository.existsByEmailIgnoreCaseAndIsArchivedFalse(normalizedEmail))
                        || (phone != null && leadRepository.existsByPhoneAndIsArchivedFalse(phone))) {
                    skippedDuplicateCount++;
                    continue;
                }

                LeadPriority priority = LeadPriority.MEDIUM;
                if (priorityStr != null) {
                    try {
                        priority = LeadPriority.valueOf(priorityStr.toUpperCase());
                    } catch (IllegalArgumentException ex) {
                        failedCount++;
                        errors.add("Row " + lineNumber + ": invalid priority '" + priorityStr + "'");
                        continue;
                    }
                }

                LeadSource source = sourceName != null
                        ? leadSourceRepository.findByNameIgnoreCase(sourceName).orElse(null)
                        : null;

                Lead lead = new Lead();
                lead.setFirstName(firstName);
                lead.setLastName(lastName);
                lead.setEmail(normalizedEmail);
                lead.setPhone(phone);
                lead.setCompanyName(companyName);
                lead.setJobTitle(jobTitle);
                lead.setSource(source);
                lead.setPriority(priority);
                lead.setStatus(LeadStatus.NEW);
                lead.setAssignedTo(actorUser);
                lead.setCreatedBy(actorUser);
                lead.setNotes(notes);
                lead.setIsArchived(false);

                leadRepository.save(lead);
                importedCount++;
            }
        } catch (IOException ex) {
            throw CrmException.badRequest("Failed to read CSV file: " + ex.getMessage());
        }

        auditLogService.log(
                actorUser,
                "LEADS_IMPORTED",
                "Lead",
                null,
                "{\"imported\":" + importedCount + ",\"skipped\":" + skippedDuplicateCount + "}",
                ipAddress
        );

        return LeadImportResponse.builder()
                .totalRows(totalRows)
                .importedCount(importedCount)
                .skippedDuplicateCount(skippedDuplicateCount)
                .failedCount(failedCount)
                .errors(errors)
                .build();
    }

    @Transactional(readOnly = true)
    public byte[] exportCsv(LeadStatus status, Long assignedToId, Boolean archived, CustomUserDetails actor) {
        Long effectiveAssignedToId = actor.getRoleName() == RoleName.EMPLOYEE ? actor.getId() : assignedToId;
        Boolean effectiveArchived = archived != null ? archived : Boolean.FALSE;
        boolean excludeSuperAdmin = actor.getRoleName() != RoleName.SUPER_ADMIN;

        List<Lead> leads = leadRepository.findAllForExport(status, effectiveAssignedToId, effectiveArchived, excludeSuperAdmin);

        StringBuilder sb = new StringBuilder();
        sb.append("ID,FirstName,LastName,Email,Phone,CompanyName,JobTitle,Source,Status,Priority,AssignedTo,CreatedAt\n");

        for (Lead lead : leads) {
            sb.append(lead.getId()).append(',')
              .append(csvEscape(lead.getFirstName())).append(',')
              .append(csvEscape(lead.getLastName())).append(',')
              .append(csvEscape(lead.getEmail())).append(',')
              .append(csvEscape(lead.getPhone())).append(',')
              .append(csvEscape(lead.getCompanyName())).append(',')
              .append(csvEscape(lead.getJobTitle())).append(',')
              .append(csvEscape(lead.getSource() != null ? lead.getSource().getName() : "")).append(',')
              .append(lead.getStatus()).append(',')
              .append(lead.getPriority()).append(',')
              .append(csvEscape(lead.getAssignedTo() != null ? lead.getAssignedTo().getFullName() : "")).append(',')
              .append(lead.getCreatedAt())
              .append('\n');
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        values.add(current.toString());
        return values;
    }

    private String col(List<String> cols, int index) {
        if (index >= cols.size()) {
            return null;
        }
        String val = cols.get(index).trim();
        return val.isEmpty() ? null : val;
    }

    private String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}