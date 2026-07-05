package com.smartclaim.claim.repository;

import com.smartclaim.claim.entity.Claim;
import com.smartclaim.claim.entity.ClaimCategory;
import com.smartclaim.claim.entity.ClaimStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace.NONE;

/**
 * Runs Flyway's real migrations against a real Postgres container - a unit test with mocked
 * repositories can never catch a wrong column type, a JSONB mapping mistake, or a migration
 * that doesn't match the entity. Deliberately scoped to @DataJpaTest (not @SpringBootTest) so
 * it only boots JPA infrastructure - no Kafka listeners, no Eureka client, no web layer.
 *
 * disabledWithoutDocker: skips (not fails) in environments where Testcontainers can't reach a
 * working Docker Engine API - e.g. sandboxes that support the `docker` CLI for builds but don't
 * expose the lower-level Engine API docker-java needs to programmatically start containers.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = NONE)
@Testcontainers(disabledWithoutDocker = true)
class ClaimRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private ClaimCategoryRepository claimCategoryRepository;

    @Test
    void flywaySeedsTheThreeDefaultClaimCategories() {
        List<ClaimCategory> categories = claimCategoryRepository.findAll();

        assertThat(categories).extracting(ClaimCategory::getName).containsExactlyInAnyOrder("Auto", "Home", "Health");
    }

    @Test
    void savesAndReloadsClaimWithJsonbRequiredDocuments() {
        ClaimCategory autoCategory = claimCategoryRepository.findByName("Auto").orElseThrow();
        Claim claim = new Claim("CLM-TEST-000001", "POL-999", UUID.randomUUID(), autoCategory, "Test claim", new BigDecimal("1234.56"));

        Claim saved = claimRepository.saveAndFlush(claim);

        Claim reloaded = claimRepository.findByClaimNumber("CLM-TEST-000001").orElseThrow();
        assertThat(reloaded.getId()).isEqualTo(saved.getId());
        assertThat(reloaded.getStatus()).isEqualTo(ClaimStatus.SUBMITTED);
        assertThat(reloaded.getCategory().getRequiredDocuments()).contains("CLAIM_FORM");
    }

    @Test
    void findByCustomerIdOrderByCreatedAtDesc_returnsOnlyThatCustomersClaims() {
        ClaimCategory homeCategory = claimCategoryRepository.findByName("Home").orElseThrow();
        UUID customerId = UUID.randomUUID();
        claimRepository.save(new Claim("CLM-TEST-000002", "POL-1", customerId, homeCategory, "First", BigDecimal.TEN));
        claimRepository.save(new Claim("CLM-TEST-000003", "POL-2", customerId, homeCategory, "Second", BigDecimal.TEN));
        claimRepository.save(new Claim("CLM-TEST-000004", "POL-3", UUID.randomUUID(), homeCategory, "Someone else's", BigDecimal.TEN));

        List<Claim> claims = claimRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);

        assertThat(claims).hasSize(2);
        assertThat(claims).allMatch(c -> c.getCustomerId().equals(customerId));
    }
}
