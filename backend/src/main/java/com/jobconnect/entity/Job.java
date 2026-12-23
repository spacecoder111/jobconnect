package com.jobconnect.entity;

import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.WorkMode;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "jobs")
@EntityListeners(AuditingEntityListener.class)
public class Job {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;

    @Column(nullable = false, length = 30)
    private String source = "DIRECT";

    @Column(name = "external_id", length = 191)
    private String externalId;

    @Column(name = "external_url", length = 1000)
    private String externalUrl;

    @Column(name = "external_company_name", length = 180)
    private String externalCompanyName;

    @Column(name = "external_company_logo", length = 500)
    private String externalCompanyLogo;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, unique = true, length = 240)
    private String slug;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String description;

    @Column(columnDefinition = "LONGTEXT")
    private String requirements;

    @Column(name = "skills_required", nullable = false, columnDefinition = "TEXT")
    private String skillsRequired;

    @Column(name = "screening_questions_json", columnDefinition = "JSON")
    private String screeningQuestionsJson;

    @Column(nullable = false, length = 150)
    private String location;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false, length = 20)
    private WorkMode workMode = WorkMode.HYBRID;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_type", nullable = false, length = 25)
    private JobType jobType = JobType.FULL_TIME;

    @Column(name = "min_salary")
    private Integer minSalary;

    @Column(name = "max_salary")
    private Integer maxSalary;

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Column(name = "experience_min", nullable = false)
    private int experienceMin = 0;

    @Column(name = "experience_max")
    private Integer experienceMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private JobStatus status = JobStatus.ACTIVE;

    private LocalDate deadline;

    @Column(name = "views_count", nullable = false)
    private long viewsCount = 0;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRequirements() { return requirements; }
    public void setRequirements(String requirements) { this.requirements = requirements; }
    public String getSkillsRequired() { return skillsRequired; }
    public void setSkillsRequired(String skillsRequired) { this.skillsRequired = skillsRequired; }
    public String getScreeningQuestionsJson() { return screeningQuestionsJson; }
    public void setScreeningQuestionsJson(String screeningQuestionsJson) { this.screeningQuestionsJson = screeningQuestionsJson; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public WorkMode getWorkMode() { return workMode; }
    public void setWorkMode(WorkMode workMode) { this.workMode = workMode; }
    public JobType getJobType() { return jobType; }
    public void setJobType(JobType jobType) { this.jobType = jobType; }
    public Integer getMinSalary() { return minSalary; }
    public void setMinSalary(Integer minSalary) { this.minSalary = minSalary; }
    public Integer getMaxSalary() { return maxSalary; }
    public void setMaxSalary(Integer maxSalary) { this.maxSalary = maxSalary; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getExperienceMin() { return experienceMin; }
    public void setExperienceMin(int experienceMin) { this.experienceMin = experienceMin; }
    public Integer getExperienceMax() { return experienceMax; }
    public void setExperienceMax(Integer experienceMax) { this.experienceMax = experienceMax; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public long getViewsCount() { return viewsCount; }
    public void setViewsCount(long viewsCount) { this.viewsCount = viewsCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getExternalUrl() { return externalUrl; }
    public void setExternalUrl(String externalUrl) { this.externalUrl = externalUrl; }
    public String getExternalCompanyName() { return externalCompanyName; }
    public void setExternalCompanyName(String externalCompanyName) { this.externalCompanyName = externalCompanyName; }
    public String getExternalCompanyLogo() { return externalCompanyLogo; }
    public void setExternalCompanyLogo(String externalCompanyLogo) { this.externalCompanyLogo = externalCompanyLogo; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
    public boolean isExternal() { return externalUrl != null && !externalUrl.isBlank(); }
}
