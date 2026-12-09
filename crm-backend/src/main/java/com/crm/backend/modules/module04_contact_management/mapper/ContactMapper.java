package com.crm.backend.modules.module04_contact_management.mapper;

import com.crm.backend.modules.module04_contact_management.dto.ContactResponse;
import com.crm.backend.modules.module04_contact_management.dto.ContactSummaryResponse;
import com.crm.backend.modules.module04_contact_management.entity.Contact;
import org.springframework.stereotype.Component;

@Component
public class ContactMapper {

    public ContactResponse toResponse(Contact contact, long dealCount, long activityCount) {
        return ContactResponse.builder()
                .id(contact.getId())
                .firstName(contact.getFirstName())
                .lastName(contact.getLastName())
                .fullName(contact.getFullName())
                .email(contact.getEmail())
                .phone(contact.getPhone())
                .designation(contact.getDesignation())
                .companyId(contact.getCompanyId())
                .companyName(contact.getCompanyName())
                .notes(contact.getNotes())
                .ownerId(contact.getOwner() != null ? contact.getOwner().getId() : null)
                .ownerName(contact.getOwner() != null ? contact.getOwner().getFullName() : null)
                .createdById(contact.getCreatedBy() != null ? contact.getCreatedBy().getId() : null)
                .createdByName(contact.getCreatedBy() != null ? contact.getCreatedBy().getFullName() : null)
                .isArchived(contact.getIsArchived())
                .dealCount(dealCount)
                .activityCount(activityCount)
                .createdAt(contact.getCreatedAt())
                .updatedAt(contact.getUpdatedAt())
                .build();
    }

    public ContactSummaryResponse toSummaryResponse(Contact contact) {
        return ContactSummaryResponse.builder()
                .id(contact.getId())
                .fullName(contact.getFullName())
                .email(contact.getEmail())
                .phone(contact.getPhone())
                .companyId(contact.getCompanyId())
                .companyName(contact.getCompanyName())
                .build();
    }
}