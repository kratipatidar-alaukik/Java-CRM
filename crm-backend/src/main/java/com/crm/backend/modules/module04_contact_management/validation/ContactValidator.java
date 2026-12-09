package com.crm.backend.modules.module04_contact_management.validation;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module04_contact_management.dto.CreateContactRequest;
import com.crm.backend.modules.module04_contact_management.dto.UpdateContactRequest;
import com.crm.backend.modules.module04_contact_management.repository.ContactRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ContactValidator {

    private final ContactRepository contactRepository;

    public void validateForCreate(CreateContactRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (contactRepository.existsByEmailIgnoreCase(email)) {
            throw CrmException.conflict("A contact with email '" + email + "' already exists");
        }

        String phone = trimOrNull(request.getPhone());
        if (phone != null && contactRepository.existsByPhone(phone)) {
            throw CrmException.conflict("A contact with phone '" + phone + "' already exists");
        }
    }

    public void validateForUpdate(Long contactId, UpdateContactRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (contactRepository.existsByEmailIgnoreCaseAndIdNot(email, contactId)) {
            throw CrmException.conflict("Another contact with email '" + email + "' already exists");
        }

        String phone = trimOrNull(request.getPhone());
        if (phone != null && contactRepository.existsByPhoneAndIdNot(phone, contactId)) {
            throw CrmException.conflict("Another contact with phone '" + phone + "' already exists");
        }
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}