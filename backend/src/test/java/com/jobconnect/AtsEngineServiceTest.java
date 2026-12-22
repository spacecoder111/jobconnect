package com.jobconnect;

import com.jobconnect.dto.AtsDtos.AtsAnalysisResult;
import com.jobconnect.service.AtsEngineService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AtsEngineServiceTest {

    private final AtsEngineService ats = new AtsEngineService();

    @Test
    void strongMatchingResumeScoresHigh() {
        String resume = """
                Aarav Mehta
                aarav@example.com | +91-9811122233 | linkedin.com/in/aarav | github.com/aarav

                SUMMARY
                Senior Java Backend Engineer with 5 years of experience scaling microservices.

                SKILLS
                Java, Spring Boot, MySQL, Hibernate, JPA, Docker, Kubernetes, Redis, AWS, REST API, JWT, OAuth2

                EXPERIENCE
                Senior Software Engineer - Acme Cloud
                - Architected Java Spring Boot microservices serving 120000+ users and reduced API latency by 42%.
                - Optimized MySQL indexing and Hibernate queries cutting database CPU by 35%.
                - Automated CI/CD pipelines with Docker and Kubernetes improving deploy speed by 3x.

                PROJECTS
                Payments Gateway (Java, Spring Boot, MySQL, Redis)
                - Built idempotent webhook processing handling 50000+ transactions per day.

                EDUCATION
                B.Tech Computer Science, Pune University, 2020

                CERTIFICATIONS
                AWS Certified Developer
                """;

        String jd = """
                Senior Java Backend Engineer
                Required skills: Java, Spring Boot, MySQL, Hibernate, JPA, Docker, Kubernetes, Redis, AWS, REST API, JWT, OAuth2.
                Experience building scalable microservices and optimizing database performance.
                """;

        AtsAnalysisResult res = ats.analyze(resume, jd);
        assertTrue(res.overallScore() >= 75, "Expected >=75, got " + res.overallScore());
        assertTrue(res.keywordScore() >= 80, "Expected keywordScore >=80, got " + res.keywordScore());
        assertTrue(res.matchedKeywords().size() >= 8);
        assertTrue(res.sectionScore() >= 90);
        assertTrue(res.quantificationScore() >= 50);
    }

    @Test
    void sparseUnrelatedResumeScoresLowAndReturnsSuggestions() {
        String resume = "John Doe. Likes cooking and hiking. Worked at a shop.";
        String jd = "Looking for a Kubernetes, Terraform, Docker, AWS, Python, PostgreSQL DevOps engineer.";

        AtsAnalysisResult res = ats.analyze(resume, jd);
        assertTrue(res.overallScore() < 45, "Expected <45, got " + res.overallScore());
        assertFalse(res.missingKeywords().isEmpty());
        assertFalse(res.suggestions().isEmpty());
    }
}
