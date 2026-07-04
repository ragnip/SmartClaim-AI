package com.smartclaim.claim.service;

import com.smartclaim.claim.dto.ClaimCategoryRequest;
import com.smartclaim.claim.entity.ClaimCategory;
import com.smartclaim.claim.repository.ClaimCategoryRepository;
import com.smartclaim.common.web.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ClaimCategoryService {

    private final ClaimCategoryRepository claimCategoryRepository;

    public ClaimCategoryService(ClaimCategoryRepository claimCategoryRepository) {
        this.claimCategoryRepository = claimCategoryRepository;
    }

    @Transactional(readOnly = true)
    public List<ClaimCategory> listAll() {
        return claimCategoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ClaimCategory getById(UUID id) {
        return claimCategoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Claim category " + id + " not found"));
    }

    @Transactional
    public ClaimCategory create(ClaimCategoryRequest request) {
        return claimCategoryRepository.save(new ClaimCategory(request.name(), request.requiredDocuments()));
    }

    @Transactional
    public ClaimCategory update(UUID id, ClaimCategoryRequest request) {
        ClaimCategory category = getById(id);
        category.setName(request.name());
        category.setRequiredDocuments(request.requiredDocuments());
        return claimCategoryRepository.save(category);
    }
}
