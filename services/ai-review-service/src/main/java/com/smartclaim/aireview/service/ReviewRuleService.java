package com.smartclaim.aireview.service;

import com.smartclaim.aireview.dto.ReviewRuleRequest;
import com.smartclaim.aireview.entity.ReviewRule;
import com.smartclaim.aireview.repository.ReviewRuleRepository;
import com.smartclaim.common.web.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ReviewRuleService {

    private final ReviewRuleRepository reviewRuleRepository;

    public ReviewRuleService(ReviewRuleRepository reviewRuleRepository) {
        this.reviewRuleRepository = reviewRuleRepository;
    }

    @Transactional(readOnly = true)
    public List<ReviewRule> listAll() {
        return reviewRuleRepository.findAll();
    }

    @Transactional
    public ReviewRule create(ReviewRuleRequest request) {
        return reviewRuleRepository.save(
                new ReviewRule(request.ruleName(), request.conditionExpr(), request.fallbackAction(), request.active()));
    }

    @Transactional
    public ReviewRule update(UUID id, ReviewRuleRequest request) {
        ReviewRule rule = reviewRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review rule " + id + " not found"));
        rule.setRuleName(request.ruleName());
        rule.setConditionExpr(request.conditionExpr());
        rule.setFallbackAction(request.fallbackAction());
        rule.setActive(request.active());
        return reviewRuleRepository.save(rule);
    }
}
