package com.jobconnect.repository;

import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.WorkMode;
import com.jobconnect.entity.Job;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public final class JobSpecification {

    private JobSpecification() {}

    public static Specification<Job> withFilters(
            String keyword,
            String location,
            WorkMode workMode,
            JobType jobType,
            Integer minSalary,
            Integer maxExperience,
            String skill,
            Integer postedWithinDays,
            String source
    ) {
        return (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("company", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), JobStatus.ACTIVE));

            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Join<Object, Object> companyJoin = root.join("company", JoinType.LEFT);
                Predicate inTitle = cb.like(cb.lower(root.get("title")), pattern);
                Predicate inDesc = cb.like(cb.lower(root.get("description")), pattern);
                Predicate inSkills = cb.like(cb.lower(root.get("skillsRequired")), pattern);
                Predicate inCompany = cb.like(cb.lower(companyJoin.get("name")), pattern);
                Predicate inExtCompany = cb.like(cb.lower(root.get("externalCompanyName")), pattern);
                predicates.add(cb.or(inTitle, inDesc, inSkills, inCompany, inExtCompany));
            }

            if (location != null && !location.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("location")), "%" + location.trim().toLowerCase() + "%"));
            }

            if (workMode != null) {
                predicates.add(cb.equal(root.get("workMode"), workMode));
            }

            if (jobType != null) {
                predicates.add(cb.equal(root.get("jobType"), jobType));
            }

            if (source != null && !source.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("source")), source.trim().toUpperCase()));
            }

            if (minSalary != null && minSalary > 0) {
                predicates.add(cb.or(
                        cb.greaterThanOrEqualTo(root.get("maxSalary"), minSalary),
                        cb.greaterThanOrEqualTo(root.get("minSalary"), minSalary)
                ));
            }

            if (maxExperience != null && maxExperience >= 0) {
                predicates.add(cb.lessThanOrEqualTo(root.get("experienceMin"), maxExperience));
            }

            if (skill != null && !skill.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("skillsRequired")), "%" + skill.trim().toLowerCase() + "%"));
            }

            if (postedWithinDays != null && postedWithinDays > 0) {
                Instant cutoff = Instant.now().minus(postedWithinDays, ChronoUnit.DAYS);
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), cutoff));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
