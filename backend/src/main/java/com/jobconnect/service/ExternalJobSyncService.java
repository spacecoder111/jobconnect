package com.jobconnect.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobconnect.entity.Enums.JobStatus;
import com.jobconnect.entity.Enums.JobType;
import com.jobconnect.entity.Enums.WorkMode;
import com.jobconnect.entity.Job;
import com.jobconnect.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fetches real, live job openings from legitimate, public, zero-API-key job APIs:
 * - Remotive (software-dev, data, devops, product)
 * - Jobicy (global remote roles)
 * - Arbeitnow (global onsite, hybrid, and remote roles)
 * Runs asynchronously on startup and automatically every 6 hours.
 */
@Service
public class ExternalJobSyncService {

    private static final Logger log = LoggerFactory.getLogger(ExternalJobSyncService.class);

    private static final List<String> SKILL_DICT = List.of(
            "Java", "Spring Boot", "Python", "Django", "FastAPI", "JavaScript", "TypeScript",
            "React", "Next.js", "Vue", "Angular", "Node.js", "Go", "Kotlin", "Rust", "C++", "C#",
            ".NET", "PHP", "Ruby", "Swift", "Flutter", "React Native", "Android", "iOS",
            "SQL", "MySQL", "PostgreSQL", "MongoDB", "Redis", "Kafka", "GraphQL", "REST API",
            "Docker", "Kubernetes", "Terraform", "AWS", "Azure", "GCP", "CI/CD", "Linux",
            "Git", "Tailwind CSS", "HTML", "CSS", "Machine Learning", "AI", "NLP", "PyTorch",
            "TensorFlow", "Pandas", "Spark", "Airflow", "dbt", "Snowflake", "Figma", "Product Management",
            "Marketing", "SEO", "Sales", "DevOps", "Security", "QA", "Testing", "Microservices"
    );

    private final JobRepository jobRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final AtomicReference<Instant> lastSyncedAt = new AtomicReference<>(null);

    public ExternalJobSyncService(JobRepository jobRepository, ObjectMapper objectMapper) {
        this.jobRepository = jobRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder()
                .defaultHeader("User-Agent", "JobConnect/1.0 (+https://jobconnect-jade.vercel.app)")
                .defaultHeader("Accept-Charset", "UTF-8")
                .messageConverters(converters -> {
                    converters.removeIf(c -> c instanceof StringHttpMessageConverter);
                    converters.add(0, new StringHttpMessageConverter(StandardCharsets.UTF_8));
                })
                .build();
    }

    public record SyncSummary(int added, int updated, int pruned, long totalLiveExternal, Instant syncedAt, List<String> sources) {}

    public Instant getLastSyncedAt() {
        return lastSyncedAt.get();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        // Run async so startup/healthcheck is never blocked by external HTTP latency
        CompletableFuture.runAsync(() -> {
            try {
                syncAllSources();
            } catch (Exception e) {
                log.warn("Initial external job sync encountered an issue: {}", e.getMessage());
            }
        });
    }

    // Refresh every 6 hours automatically (initial run handled asynchronously on startup)
    @Scheduled(fixedDelay = 21_600_000L, initialDelay = 21_600_000L)
    public void scheduledSync() {
        syncAllSources();
    }

    public SyncSummary syncAllSources() {
        int added = 0;
        int updated = 0;
        List<String> succeededSources = new ArrayList<>();

        int[] remotive = syncRemotive();
        if (remotive != null) {
            added += remotive[0];
            updated += remotive[1];
            succeededSources.add("REMOTIVE");
        }

        int[] jobicy = syncJobicy();
        if (jobicy != null) {
            added += jobicy[0];
            updated += jobicy[1];
            succeededSources.add("JOBICY");
        }

        int[] arbeitnow = syncArbeitnow();
        if (arbeitnow != null) {
            added += arbeitnow[0];
            updated += arbeitnow[1];
            succeededSources.add("ARBEITNOW");
        }

        int pruned = pruneExpired();
        Instant now = Instant.now();
        lastSyncedAt.set(now);
        long totalExternal = jobRepository.countBySourceNot("DIRECT");

        log.info("External job sync complete: added={}, updated={}, pruned={}, totalExternal={}, sources={}",
                added, updated, pruned, totalExternal, succeededSources);
        return new SyncSummary(added, updated, pruned, totalExternal, now, succeededSources);
    }

    @Transactional
    protected int pruneExpired() {
        try {
            return jobRepository.pruneOldExternalJobs(Instant.now().minus(45, ChronoUnit.DAYS));
        } catch (Exception e) {
            log.warn("Failed pruning stale external jobs: {}", e.getMessage());
            return 0;
        }
    }

    private int[] syncRemotive() {
        List<Job> batch = new ArrayList<>();
        int added = 0, updated = 0;
        try {
            // Pull across ALL categories (software, data, design, marketing, sales, support, HR, internships, etc.)
            String raw = restClient.get()
                    .uri("https://remotive.com/api/remote-jobs?limit=50")
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) return null;
            JsonNode jobs = objectMapper.readTree(raw).path("jobs");
            Set<String> seen = new HashSet<>();
            for (JsonNode n : jobs) {
                String extId = n.path("id").asText("");
                String title = n.path("title").asText("").trim();
                String url = n.path("url").asText("").trim();
                if (extId.isBlank() || title.isBlank() || url.isBlank() || !seen.add(extId)) continue;

                String company = n.path("company_name").asText("Remote Employer").trim();
                String logo = n.path("company_logo").asText(null);
                String location = n.path("candidate_required_location").asText("Remote (Worldwide)").trim();
                if (location.isBlank()) location = "Remote (Worldwide)";
                if (location.length() > 140) location = location.substring(0, 140);
                String desc = stripHtml(n.path("description").asText(""));
                String typeStr = n.path("job_type").asText("");
                Instant pubAt = parseInstant(n.path("publication_date").asText(""));
                List<String> tags = new ArrayList<>();
                n.path("tags").forEach(t -> tags.add(t.asText()));
                String skills = extractSkills(title + " " + desc, tags);

                Job prepared = buildExternalJob(
                        "REMOTIVE", extId, title, company, logo, url,
                        desc, skills, location, WorkMode.REMOTE, mapJobType(typeStr),
                        null, null, "USD", pubAt
                );
                if (prepared.getId() == null) added++; else updated++;
                batch.add(prepared);
            }
            saveBatch(batch);
            return new int[]{added, updated};
        } catch (Exception e) {
            log.warn("Remotive sync failed: {}", e.getMessage());
            return null;
        }
    }

    private int[] syncJobicy() {
        List<Job> batch = new ArrayList<>();
        int added = 0, updated = 0;
        try {
            String raw = restClient.get()
                    .uri("https://jobicy.com/api/v2/remote-jobs?count=50")
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) return null;
            JsonNode jobs = objectMapper.readTree(raw).path("jobs");
            for (JsonNode n : jobs) {
                String extId = n.path("id").asText("");
                String title = n.path("jobTitle").asText("").trim();
                String url = n.path("url").asText("").trim();
                if (extId.isBlank() || title.isBlank() || url.isBlank()) continue;

                String company = n.path("companyName").asText("Remote Employer").trim();
                String logo = n.path("companyLogo").asText(null);
                String location = n.path("jobGeo").asText("Remote").trim();
                if (location.isBlank()) location = "Remote";
                if (location.length() > 140) location = location.substring(0, 140);
                String desc = stripHtml(n.path("jobDescription").asText(n.path("jobExcerpt").asText("")));
                String typeStr = n.path("jobType").isArray() && !n.path("jobType").isEmpty()
                        ? n.path("jobType").get(0).asText("") : "";
                Integer minSal = n.path("annualSalaryMin").canConvertToInt() && n.path("annualSalaryMin").asInt() > 0
                        ? n.path("annualSalaryMin").asInt() : null;
                Integer maxSal = n.path("annualSalaryMax").canConvertToInt() && n.path("annualSalaryMax").asInt() > 0
                        ? n.path("annualSalaryMax").asInt() : null;
                String currency = n.path("salaryCurrency").asText("USD").trim();
                if (currency.isBlank()) currency = "USD";
                Instant pubAt = parseInstant(n.path("pubDate").asText(""));
                String skills = extractSkills(title + " " + desc, List.of());

                Job prepared = buildExternalJob(
                        "JOBICY", extId, title, company, logo, url,
                        desc, skills, location, WorkMode.REMOTE, mapJobType(typeStr),
                        minSal, maxSal, currency, pubAt
                );
                if (prepared.getId() == null) added++; else updated++;
                batch.add(prepared);
            }
            saveBatch(batch);
            return new int[]{added, updated};
        } catch (Exception e) {
            log.warn("Jobicy sync failed: {}", e.getMessage());
            return null;
        }
    }

    private int[] syncArbeitnow() {
        List<Job> batch = new ArrayList<>();
        int added = 0, updated = 0;
        try {
            String raw = restClient.get()
                    .uri("https://www.arbeitnow.com/api/job-board-api")
                    .retrieve()
                    .body(String.class);
            if (raw == null || raw.isBlank()) return null;
            JsonNode data = objectMapper.readTree(raw).path("data");
            Set<String> seen = new HashSet<>();
            int limit = Math.min(60, data.size());
            for (int i = 0; i < limit; i++) {
                JsonNode n = data.get(i);
                String extId = n.path("slug").asText("").trim();
                String title = n.path("title").asText("").trim();
                String url = n.path("url").asText("").trim();
                if (extId.isBlank() || title.isBlank() || url.isBlank() || !seen.add(extId)) continue;

                String company = n.path("company_name").asText("Global Employer").trim();
                String location = n.path("location").asText("Global").trim();
                if (location.length() > 140) location = location.substring(0, 140);
                boolean remote = n.path("remote").asBoolean(false);
                String desc = stripHtml(n.path("description").asText(""));
                String typeStr = n.path("job_types").isArray() && !n.path("job_types").isEmpty()
                        ? n.path("job_types").get(0).asText("") : "";
                long epoch = n.path("created_at").asLong(0);
                Instant pubAt = epoch > 0 ? Instant.ofEpochSecond(epoch) : Instant.now();
                List<String> tags = new ArrayList<>();
                n.path("tags").forEach(t -> tags.add(t.asText()));
                String skills = extractSkills(title + " " + desc, tags);

                Job prepared = buildExternalJob(
                        "ARBEITNOW", extId, title, company, null, url,
                        desc, skills, location, remote ? WorkMode.REMOTE : WorkMode.ONSITE, mapJobType(typeStr),
                        null, null, "EUR", pubAt
                );
                if (prepared.getId() == null) added++; else updated++;
                batch.add(prepared);
            }
            saveBatch(batch);
            return new int[]{added, updated};
        } catch (Exception e) {
            log.warn("Arbeitnow sync failed: {}", e.getMessage());
            return null;
        }
    }

    @Transactional
    protected void saveBatch(List<Job> batch) {
        if (!batch.isEmpty()) {
            jobRepository.saveAll(batch);
        }
    }

    private Job buildExternalJob(
            String source, String externalId, String title, String companyName, String companyLogo,
            String externalUrl, String description, String skillsCsv, String location,
            WorkMode workMode, JobType jobType, Integer minSalary, Integer maxSalary,
            String currency, Instant publishedAt
    ) {
        String safeTitle = truncate(stripHtml(title).replaceAll("\\s+", " ").trim(), 195);
        String safeCompany = truncate(stripHtml(companyName).replaceAll("\\s+", " ").trim(), 175);
        String safeExtId = truncate(externalId, 185);
        String safeDesc = description.isBlank()
                ? "View complete job description and apply directly on the official employer listing."
                : truncate(description, 12000);

        Optional<Job> existingOpt = jobRepository.findBySourceAndExternalId(source, safeExtId);
        boolean isNew = existingOpt.isEmpty();
        Job job = existingOpt.orElseGet(Job::new);

        job.setCompany(null);
        job.setSource(source);
        job.setExternalId(safeExtId);
        job.setExternalUrl(truncate(externalUrl, 990));
        job.setExternalCompanyName(safeCompany);
        job.setExternalCompanyLogo(companyLogo == null || companyLogo.isBlank() ? null : truncate(companyLogo, 490));
        job.setTitle(safeTitle);
        if (isNew) {
            job.setSlug(buildSlug(source, safeExtId));
        }
        job.setDescription(safeDesc);
        job.setSkillsRequired(skillsCsv.isBlank() ? "Communication,Problem Solving" : truncate(skillsCsv, 950));
        String cleanLoc = stripHtml(location).replaceAll("\\s+", " ").trim();
        job.setLocation(truncate(cleanLoc.isBlank() ? "Remote" : cleanLoc, 145));
        job.setWorkMode(workMode);
        job.setJobType(jobType);
        job.setMinSalary(minSalary);
        job.setMaxSalary(maxSalary);
        job.setCurrency(truncate(currency.toUpperCase(Locale.ROOT), 10));
        job.setExperienceMin(inferMinExp(safeTitle));
        job.setStatus(JobStatus.ACTIVE);
        job.setPublishedAt(publishedAt == null ? Instant.now() : publishedAt);

        return job;
    }

    private String buildSlug(String source, String extId) {
        String clean = (source.toLowerCase(Locale.ROOT) + "-" + extId.toLowerCase(Locale.ROOT))
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return truncate(clean, 235);
    }

    private static final Pattern DECIMAL_ENTITY = Pattern.compile("&#(\\d{1,7});");
    private static final Pattern HEX_ENTITY = Pattern.compile("&#[xX]([0-9a-fA-F]{1,6});");

    static String stripHtml(String html) {
        if (html == null || html.isBlank()) return "";
        String text = html
                // Decode entities once BEFORE stripping tags in case tags themselves were escaped (&lt;p&gt;)
                .replace("&lt;", "<")
                .replace("&gt;", ">");
        text = text
                .replaceAll("(?i)<script[^>]*>[\\s\\S]*?</script>", " ")
                .replaceAll("(?i)<style[^>]*>[\\s\\S]*?</style>", " ")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|div|h[1-6]|tr|section|article|blockquote)>", "\n\n")
                .replaceAll("(?i)</li>", "\n")
                .replaceAll("(?i)<li[^>]*>", "• ")
                .replaceAll("<[^>]+>", " ");

        // Decode named, decimal, and hex HTML entities (2 passes handles double-encoding like &amp;mdash;)
        text = decodeHtmlEntities(decodeHtmlEntities(text));

        // Normalize spaces & excessive blank lines while preserving readable paragraphs
        text = text.replace('\u00A0', ' ')
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll(" *\\n *", "\n")
                .replaceAll("\\n{3,}", "\n\n");
        return text.trim();
    }

    static String decodeHtmlEntities(String input) {
        if (input == null || !input.contains("&")) return input == null ? "" : input;
        String s = input
                .replace("&nbsp;", " ")
                .replace("&apos;", "'")
                .replace("&quot;", "\"")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&ndash;", "–")
                .replace("&mdash;", "—")
                .replace("&lsquo;", "‘")
                .replace("&rsquo;", "’")
                .replace("&ldquo;", "“")
                .replace("&rdquo;", "”")
                .replace("&hellip;", "…")
                .replace("&bull;", "•")
                .replace("&middot;", "·")
                .replace("&copy;", "©")
                .replace("&reg;", "®")
                .replace("&trade;", "™")
                .replace("&euro;", "€")
                .replace("&pound;", "£")
                .replace("&amp;", "&");

        Matcher dec = DECIMAL_ENTITY.matcher(s);
        StringBuilder sbDec = new StringBuilder();
        while (dec.find()) {
            try {
                int codePoint = Integer.parseInt(dec.group(1));
                dec.appendReplacement(sbDec, Matcher.quoteReplacement(new String(Character.toChars(codePoint))));
            } catch (Exception ignored) {
                dec.appendReplacement(sbDec, Matcher.quoteReplacement(dec.group(0)));
            }
        }
        dec.appendTail(sbDec);

        Matcher hex = HEX_ENTITY.matcher(sbDec.toString());
        StringBuilder sbHex = new StringBuilder();
        while (hex.find()) {
            try {
                int codePoint = Integer.parseInt(hex.group(1), 16);
                hex.appendReplacement(sbHex, Matcher.quoteReplacement(new String(Character.toChars(codePoint))));
            } catch (Exception ignored) {
                hex.appendReplacement(sbHex, Matcher.quoteReplacement(hex.group(0)));
            }
        }
        hex.appendTail(sbHex);
        return sbHex.toString();
    }

    private String extractSkills(String text, List<String> tags) {
        Set<String> found = new LinkedHashSet<>();
        String lower = text.toLowerCase(Locale.ROOT);
        for (String skill : SKILL_DICT) {
            Pattern p = Pattern.compile("(?<![a-z0-9])" + Pattern.quote(skill.toLowerCase(Locale.ROOT)) + "(?![a-z0-9])");
            Matcher m = p.matcher(lower);
            if (m.find()) {
                found.add(skill);
            }
            if (found.size() >= 10) break;
        }
        for (String t : tags) {
            if (found.size() >= 12) break;
            String cleanTag = stripHtml(t).replaceAll("\\s+", " ").trim();
            if (cleanTag.length() >= 2 && cleanTag.length() <= 30) {
                found.add(cleanTag);
            }
        }
        return String.join(",", found);
    }

    private JobType mapJobType(String raw) {
        String s = raw == null ? "" : raw.toLowerCase(Locale.ROOT);
        if (s.contains("intern")) return JobType.INTERNSHIP;
        if (s.contains("part")) return JobType.PART_TIME;
        if (s.contains("contract") || s.contains("freelance")) return JobType.CONTRACT;
        return JobType.FULL_TIME;
    }

    private int inferMinExp(String title) {
        String t = title.toLowerCase(Locale.ROOT);
        if (t.contains("intern") || t.contains("junior") || t.contains("entry") || t.contains("graduate")) return 0;
        if (t.contains("senior") || t.contains("lead") || t.contains("staff") || t.contains("principal")) return 4;
        if (t.contains("director") || t.contains("head") || t.contains("vp")) return 8;
        return 1;
    }

    private Instant parseInstant(String s) {
        if (s == null || s.isBlank()) return Instant.now();
        try {
            return OffsetDateTime.parse(s).toInstant();
        } catch (Exception e) {
            try {
                return Instant.parse(s.endsWith("Z") ? s : s + "Z");
            } catch (Exception ignored) {
                return Instant.now();
            }
        }
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) : s;
    }
}
