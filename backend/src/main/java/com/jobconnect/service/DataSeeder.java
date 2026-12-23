package com.jobconnect.service;

import com.jobconnect.entity.Enums.AuthProvider;
import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.User;
import com.jobconnect.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Ensures baseline admin/test accounts exist with real BCrypt-12 hashes when SEED_SAMPLE_DATA=true.
 * Demo/fake job postings are NO LONGER seeded — real live jobs are automatically pulled from
 * Remotive, Jobicy, and Arbeitnow by {@link ExternalJobSyncService}.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;

    public DataSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${SEED_SAMPLE_DATA:true}") boolean seedEnabled
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) return;

        ensureUser("admin@jobconnect.app", "JobConnect Admin", "Admin@123456", Role.ADMIN,
                PlanType.PRO_PASS_90D, "Bengaluru, India", "Platform Administrator", 10, "Security,Operations");

        ensureUser("candidate@example.com", "Aarav Mehta", "Candidate@123", Role.CANDIDATE,
                PlanType.FREE, "Pune, India", "Full-Stack Software Engineer (Java & React)", 3,
                "Java,Spring Boot,React,TypeScript,MySQL,Docker,REST API,Git,Tailwind CSS");

        log.info("DataSeeder verified baseline accounts (fake jobs disabled; real jobs synced via ExternalJobSyncService).");
    }

    private User ensureUser(String email, String name, String rawPassword, Role role, PlanType plan,
                            String location, String headline, int expYears, String skillsCsv) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setFullName(name);
            u.setPasswordHash(passwordEncoder.encode(rawPassword));
            u.setAuthProvider(AuthProvider.LOCAL);
            u.setRole(role);
            u.setEmailVerified(true);
            u.setPlanType(plan);
            if (plan.isPro()) {
                u.setPlanExpiresAt(Instant.now().plus(plan.getDurationDays(), ChronoUnit.DAYS));
            }
            u.setAtsResetDate(LocalDate.now());
            u.setLocation(location);
            u.setHeadline(headline);
            u.setExperienceYears(expYears);
            u.setSkillsCsv(skillsCsv);
            u.setEnabled(true);
            return userRepository.save(u);
        });
    }
}
