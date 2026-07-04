package com.smartclaim.aireview.repository;

import com.smartclaim.aireview.entity.ReviewRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReviewRuleRepository extends JpaRepository<ReviewRule, UUID> {

    List<ReviewRule> findByActiveTrue();
}
