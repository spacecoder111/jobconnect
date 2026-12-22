package com.jobconnect.service;

import com.jobconnect.entity.Company;
import com.jobconnect.entity.Enums.AuthProvider;
import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.PlanType;
import com.jobconnect.entity.Enums.Role;
import com.jobconnect.entity.Enums.WorkMode;
import com.jobconnect.entity.Job;
import com.jobconnect.entity.User;
import com.jobconnect.repository.CompanyRepository;
import com.jobconnect.repository.JobRepository;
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
 * Ensures initial seeded accounts have real BCrypt-12 encoded passwords (never placeholder hashes)
 * and seeds sample companies/jobs idempotently when SEED_SAMPLE_DATA=true.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;

    public DataSeeder(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            PasswordEncoder passwordEncoder,
            @Value("${SEED_SAMPLE_DATA:true}") boolean seedEnabled
    ) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) return;

        ensureUser("admin@jobconnect.app", "JobConnect Admin", "Admin@123456", Role.ADMIN,
                PlanType.PRO_PASS_90D, "Bengaluru, India", "Platform Administrator", 10, "Security,Operations");

        User nexusRecruiter = ensureUser("recruiter@nexustech.in", "Priya Sharma", "Recruiter@123", Role.RECRUITER,
                PlanType.PRO_MONTHLY, "Bengaluru, India", "Head of Talent Acquisition at NexusTech", 7, "Technical Recruiting,Hiring");

        User finpayRecruiter = ensureUser("recruiter@finpay.in", "Rohan Verma", "Recruiter@123", Role.RECRUITER,
                PlanType.FREE, "Mumbai, India", "Engineering Recruiter at FinPay Systems", 5, "Talent Strategy,FinTech");

        ensureUser("candidate@example.com", "Aarav Mehta", "Candidate@123", Role.CANDIDATE,
                PlanType.FREE, "Pune, India", "Full-Stack Software Engineer (Java & React)", 3,
                "Java,Spring Boot,React,TypeScript,MySQL,Docker,REST API,Git,Tailwind CSS");

        Company nexus = ensureCompany(nexusRecruiter, "NexusTech Labs", "https://nexustech.example.com",
                "Cloud & SaaS", "201-500", "Bengaluru, India",
                "NexusTech builds distributed developer platforms, real-time analytics pipelines, and AI-assisted enterprise software serving over 4,000 teams globally.");

        Company finpay = ensureCompany(finpayRecruiter, "FinPay Systems", "https://finpay.example.com",
                "FinTech & Payments", "501-1000", "Mumbai, India",
                "FinPay powers instant UPI, merchant settlements, and cross-border treasury infrastructure for modern businesses across India and Southeast Asia.");

        ensureJob(nexus, "senior-java-backend-engineer-nexustech",
                "Senior Java Backend Engineer",
                "We are looking for a Senior Java Backend Engineer to design and scale high-throughput microservices powering our developer cloud platform. You will own API design, database schema evolution, caching layers, observability, and mentoring mid-level engineers.",
                "- 4+ years of production experience in Java and Spring Boot.\n- Deep knowledge of MySQL/PostgreSQL, JPA/Hibernate, and transaction isolation.\n- Experience with Docker, Kubernetes, Redis, and AWS/GCP.",
                "Java,Spring Boot,MySQL,Hibernate,JPA,Docker,Kubernetes,Redis,REST API,Microservices,OAuth2,JWT,AWS",
                "[\"How many years of production Java 21 and Spring Boot experience do you have?\",\"Describe a database bottleneck you resolved in production.\"]",
                "Bengaluru, India", WorkMode.HYBRID, JobType.FULL_TIME, 2200000, 3800000, 4, 8);

        ensureJob(nexus, "full-stack-engineer-react-spring-boot-nexustech",
                "Full-Stack Engineer (React + Spring Boot)",
                "Join our core product team building responsive, mobile-first SaaS experiences from database to pixels. You will ship customer-facing workflows using React, TypeScript, Tailwind CSS, and Spring Boot APIs.",
                "- 2+ years working with React, TypeScript, and Tailwind CSS.\n- Strong backend fundamentals in Java, Spring Boot, and relational databases.\n- Experience with REST APIs, Git, and Docker.",
                "React,TypeScript,Tailwind CSS,Java,Spring Boot,MySQL,REST API,Git,Docker,HTML,CSS,Vite",
                "[\"Share a link or summary of a full-stack app you shipped end-to-end.\",\"What is your current notice period?\"]",
                "Remote", WorkMode.REMOTE, JobType.FULL_TIME, 1400000, 2600000, 2, 5);

        ensureJob(finpay, "payments-platform-engineer-finpay",
                "Payments Platform Engineer (FinTech)",
                "Build ultra-reliable UPI, card processing, and webhook reconciliation services handling millions of daily transactions. Security, idempotency, and zero-downtime deployments are core to this role.",
                "- 3+ years building backend systems in Java, Go, or Kotlin.\n- Experience with transactional integrity, Kafka/RabbitMQ, and MySQL.\n- Familiarity with Razorpay/Stripe/UPI payment flows is a strong plus.",
                "Java,Spring Boot,MySQL,Kafka,Redis,Payments,UPI,Microservices,Security,Docker,CI/CD",
                "[\"Have you implemented idempotent webhook handling or ledger systems before?\",\"Are you comfortable working from our Mumbai office 3 days a week?\"]",
                "Mumbai, India", WorkMode.HYBRID, JobType.FULL_TIME, 1800000, 3200000, 3, 7);

        ensureJob(finpay, "frontend-engineer-typescript-react-finpay",
                "Frontend Engineer (TypeScript & React)",
                "Craft blazing-fast merchant dashboards, checkout flows, and analytics interfaces used by 100,000+ businesses across India. You will care deeply about typography, accessibility, and mobile UX.",
                "- 2+ years of deep experience with React 18+, TypeScript, and Tailwind CSS.\n- Proficiency with React Router, React Hook Form, Zod, and REST integration.\n- Strong eye for responsive mobile-first layouts.",
                "React,TypeScript,JavaScript,Tailwind CSS,Vite,React Router,Zod,REST API,Accessibility,Performance",
                "[\"How do you handle silent JWT refresh tokens safely in a React SPA?\"]",
                "Pune, India", WorkMode.REMOTE, JobType.FULL_TIME, 1200000, 2200000, 2, 5);

        ensureJob(nexus, "devops-cloud-reliability-engineer-nexustech",
                "DevOps & Cloud Reliability Engineer",
                "Own our AWS infrastructure, Kubernetes clusters, Terraform modules, CI/CD pipelines, and 99.99% uptime SLOs. Help engineering teams ship safely multiple times a day.",
                "- 3+ years managing AWS/GCP, Docker, Kubernetes, and Terraform.\n- Experience with GitHub Actions, Prometheus, Grafana, and Nginx.\n- Solid Linux networking, TLS/SSL, and secret management practices.",
                "AWS,Docker,Kubernetes,Terraform,CI/CD,GitHub Actions,Linux,Nginx,Prometheus,Grafana,Security",
                "[\"What is the largest production cluster you have operated and monitored?\"]",
                "Hyderabad, India", WorkMode.HYBRID, JobType.FULL_TIME, 1600000, 3000000, 3, 6);

        ensureJob(finpay, "software-engineering-intern-backend-finpay",
                "Software Engineering Intern (Backend)",
                "A 6-month paid internship for final-year CS/IT students eager to build real FinTech APIs, write clean SQL migrations, and learn production engineering from senior mentors.",
                "- Strong fundamentals in Data Structures, Algorithms, OOP, and SQL.\n- Familiarity with Java, Spring Boot, Git, and REST APIs.",
                "Java,Spring Boot,SQL,MySQL,REST API,Git,Data Structures,Algorithms",
                "[\"When are you available to start and for how many months?\"]",
                "Mumbai, India", WorkMode.ONSITE, JobType.INTERNSHIP, 480000, 720000, 0, 1);

        log.info("DataSeeder verified seed accounts, companies, and jobs.");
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

    private Company ensureCompany(User recruiter, String name, String website, String industry,
                                  String size, String location, String description) {
        return companyRepository.findByRecruiterId(recruiter.getId()).orElseGet(() -> {
            Company c = new Company();
            c.setRecruiter(recruiter);
            c.setName(name);
            c.setWebsite(website);
            c.setIndustry(industry);
            c.setCompanySize(size);
            c.setLocation(location);
            c.setDescription(description);
            c.setVerified(true);
            return companyRepository.save(c);
        });
    }

    private void ensureJob(Company company, String slug, String title, String description, String requirements,
                           String skills, String screeningJson, String location, WorkMode workMode,
                           JobType jobType, int minSalary, int maxSalary, int expMin, int expMax) {
        if (jobRepository.findBySlug(slug).isPresent()) return;
        Job j = new Job();
        j.setCompany(company);
        j.setSlug(slug);
        j.setTitle(title);
        j.setDescription(description);
        j.setRequirements(requirements);
        j.setSkillsRequired(skills);
        j.setScreeningQuestionsJson(screeningJson);
        j.setLocation(location);
        j.setWorkMode(workMode);
        j.setJobType(jobType);
        j.setMinSalary(minSalary);
        j.setMaxSalary(maxSalary);
        j.setCurrency("INR");
        j.setExperienceMin(expMin);
        j.setExperienceMax(expMax);
        j.setStatus(JobStatus.ACTIVE);
        j.setDeadline(LocalDate.now().plusDays(45));
        jobRepository.save(j);
    }
}
