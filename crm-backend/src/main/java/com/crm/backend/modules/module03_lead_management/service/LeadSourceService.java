package com.crm.backend.modules.module03_lead_management.service;

import com.crm.backend.common.exception.CrmException;
import com.crm.backend.modules.module03_lead_management.dto.LeadSourceRequest;
import com.crm.backend.modules.module03_lead_management.dto.LeadSourceResponse;
import com.crm.backend.modules.module03_lead_management.entity.LeadSource;
import com.crm.backend.modules.module03_lead_management.mapper.LeadSourceMapper;
import com.crm.backend.modules.module03_lead_management.repository.LeadSourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LeadSourceService {

    private final LeadSourceRepository leadSourceRepository;
    private final LeadSourceMapper leadSourceMapper;

    @Transactional(readOnly = true)
    public List<LeadSourceResponse> listSources(boolean activeOnly) {
        List<LeadSource> sources = activeOnly
                ? leadSourceRepository.findByIsActiveTrueOrderByNameAsc()
                : leadSourceRepository.findAllByOrderByNameAsc();

        return sources.stream()
                .map(leadSourceMapper::toResponse)
                .toList();
    }

    @Transactional
    public LeadSourceResponse createSource(LeadSourceRequest request) {
        String name = request.getName().trim();
        if (leadSourceRepository.existsByNameIgnoreCase(name)) {
            throw CrmException.conflict("Lead source '" + name + "' already exists");
        }

        LeadSource source = new LeadSource();
        source.setName(name);
        source.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        source.setIsActive(request.getIsActive() != null ? request.getIsActive() : true);

        return leadSourceMapper.toResponse(leadSourceRepository.save(source));
    }

    @Transactional
    public LeadSourceResponse updateSource(Long id, LeadSourceRequest request) {
        LeadSource source = leadSourceRepository.findById(id)
                .orElseThrow(() -> CrmException.notFound("Lead source not found with id: " + id));

        String name = request.getName().trim();
        if (leadSourceRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw CrmException.conflict("Lead source '" + name + "' already exists");
        }

        source.setName(name);
        source.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        if (request.getIsActive() != null) {
            source.setIsActive(request.getIsActive());
        }

        return leadSourceMapper.toResponse(leadSourceRepository.save(source));
    }
}