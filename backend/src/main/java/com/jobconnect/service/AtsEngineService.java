package com.jobconnect.service;

import com.jobconnect.dto.AtsDtos.AtsAnalysisResult;
import com.jobconnect.dto.AtsDtos.AtsSuggestion;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic TF-IDF + NLP keyword, section, quantification, and formatting ATS analyzer.
 * Runs locally with zero external dependencies and reproducible scoring.
 */
@Service
public class AtsEngineService {

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "with", "you", "your", "are", "this", "that", "from", "have", "has",
            "will", "our", "all", "can", "who", "what", "when", "where", "how", "more", "about",
            "into", "over", "also", "such", "their", "they", "them", "been", "being", "than", "then",
            "must", "should", "would", "could", "ability", "experience", "strong", "work", "working",
            "team", "teams", "years", "year", "plus", "using", "used", "role", "position", "company",
            "looking", "join", "build", "building", "help", "make", "across", "both", "well", "good",
            "including", "knowledge", "understanding", "skills", "skill", "required", "preferred",
            "responsibilities", "requirements", "qualifications", "benefits", "apply", "job", "new",
            "not", "but", "per", "etc", "via", "may", "one", "two", "three", "four", "five", "degree",
            "bachelor", "master", "computer", "science", "related", "field", "equivalent"
    );

    private static final List<String> KNOWN_SKILLS = List.of(
            "java", "spring boot", "spring security", "spring mvc", "hibernate", "jpa", "maven", "gradle",
            "python", "django", "flask", "fastapi", "javascript", "typescript", "react", "next.js", "nextjs",
            "angular", "vue", "node.js", "nodejs", "express", "html", "css", "tailwind css", "tailwind",
            "sass", "bootstrap", "redux", "zustand", "react router", "vite", "webpack", "graphql", "rest api",
            "rest apis", "microservices", "sql", "mysql", "postgresql", "postgres", "mongodb", "redis",
            "elasticsearch", "oracle", "kafka", "rabbitmq", "docker", "kubernetes", "terraform", "ansible",
            "aws", "azure", "gcp", "google cloud", "ci/cd", "github actions", "jenkins", "gitlab", "linux",
            "nginx", "prometheus", "grafana", "datadog", "oauth2", "jwt", "owasp", "security", "pci-dss",
            "razorpay", "stripe", "upi", "payments", "fintech", "git", "github", "junit", "mockito",
            "selenium", "cypress", "playwright", "zod", "react hook form", "axios", "accessibility",
            "performance", "data structures", "algorithms", "oop", "system design", "distributed systems",
            "agile", "scrum", "jira", "go", "golang", "kotlin", "rust", "c++", "c#", ".net", "php",
            "laravel", "ruby", "rails", "swift", "flutter", "react native", "android", "ios",
            "machine learning", "deep learning", "nlp", "tensorflow", "pytorch", "pandas", "numpy",
            "scikit-learn", "llm", "openai", "gemini", "spark", "airflow", "dbt", "snowflake", "bigquery",
            "power bi", "tableau", "excel", "product management", "figma", "ui/ux", "seo", "analytics",
            "serverless", "lambda", "s3", "ec2", "rds", "ecs", "eks", "flyway", "liquibase", "openapi", "swagger"
    );

    private static final List<String> ACTION_VERBS = List.of(
            "architected", "built", "designed", "developed", "implemented", "led", "launched", "optimized",
            "reduced", "increased", "improved", "scaled", "automated", "delivered", "deployed", "engineered",
            "streamlined", "migrated", "refactored", "mentored", "collaborated", "owned", "spearheaded",
            "accelerated", "eliminated", "integrated", "secured", "orchestrated", "resolved", "created"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?\\d{1,3}[\\s-]?)?\\(?\\d{3,5}\\)?[\\s-]?\\d{3,5}[\\s-]?\\d{3,5}");
    private static final Pattern METRIC_PATTERN = Pattern.compile("(\\d+\\s*%)|(₹\\s*\\d+[\\d,.]*\\s*[kKmMbBlL]?)|(\\$\\s*\\d+[\\d,.]*\\s*[kKmMbB]?)|(\\b\\d+\\+?\\s*(users|requests|req/s|rps|ms|seconds|minutes|hours|days|teams|clients|customers|transactions|orders|pipelines|microservices|apis|x|times)\\b)", Pattern.CASE_INSENSITIVE);
    private static final Pattern BULLET_PATTERN = Pattern.compile("(?m)^\\s*[•\\-*▪◦]\\s+");

    public AtsAnalysisResult analyze(String resumeText, String jobDescription) {
        String safeResume = resumeText == null ? "" : resumeText;
        String safeJd = jobDescription == null ? "" : jobDescription;

        String resumeLower = safeResume.toLowerCase(Locale.ROOT);
        String jdLower = safeJd.toLowerCase(Locale.ROOT);

        // 1. Extract JD target skills + TF-IDF top keywords
        Set<String> targetKeywords = extractTargetKeywords(jdLower);
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        for (String kw : targetKeywords) {
            if (containsKeyword(resumeLower, kw)) {
                matched.add(displayKeyword(kw));
            } else {
                missing.add(displayKeyword(kw));
            }
        }

        double exactRatio = targetKeywords.isEmpty() ? 0.5 : (double) matched.size() / targetKeywords.size();
        double cosineSim = computeTfIdfCosine(safeResume, safeJd);
        int keywordScore = clamp((int) Math.round((exactRatio * 0.72 + Math.min(1.0, cosineSim * 1.45) * 0.28) * 100));

        // 2. Section Audit (0–100)
        boolean hasSummary = containsAny(resumeLower, "summary", "profile", "objective", "about me");
        boolean hasSkills = containsAny(resumeLower, "skills", "technologies", "tech stack", "competencies");
        boolean hasExperience = containsAny(resumeLower, "experience", "employment", "work history", "internship");
        boolean hasEducation = containsAny(resumeLower, "education", "b.tech", "b.e.", "bachelor", "master", "university", "college");
        boolean hasProjects = containsAny(resumeLower, "projects", "portfolio", "open source");
        boolean hasCerts = containsAny(resumeLower, "certification", "certifications", "certificate", "aws certified");

        int sectionPoints = 0;
        if (hasSummary) sectionPoints += 18;
        if (hasSkills) sectionPoints += 22;
        if (hasExperience) sectionPoints += 26;
        if (hasEducation) sectionPoints += 18;
        if (hasProjects) sectionPoints += 10;
        if (hasCerts) sectionPoints += 6;
        int sectionScore = clamp(sectionPoints);

        // 3. Quantification Audit (0–100)
        int metricMatches = countMatches(METRIC_PATTERN, safeResume);
        int quantificationScore = clamp(Math.min(100, metricMatches * 14 + (metricMatches > 0 ? 18 : 10)));

        // 4. Formatting & Readability Audit (0–100)
        int wordCount = safeResume.trim().isEmpty() ? 0 : safeResume.trim().split("\\s+").length;
        boolean hasEmail = EMAIL_PATTERN.matcher(safeResume).find();
        boolean hasPhone = PHONE_PATTERN.matcher(safeResume).find();
        boolean hasLinks = resumeLower.contains("linkedin") || resumeLower.contains("github") || resumeLower.contains("portfolio");
        int bulletCount = countMatches(BULLET_PATTERN, safeResume);
        long actionVerbCount = ACTION_VERBS.stream().filter(v -> containsKeyword(resumeLower, v)).count();

        int fmt = 20;
        if (hasEmail) fmt += 15;
        if (hasPhone) fmt += 10;
        if (hasLinks) fmt += 10;
        if (wordCount >= 220 && wordCount <= 950) fmt += 20;
        else if (wordCount >= 120 && wordCount <= 1200) fmt += 12;
        if (bulletCount >= 5) fmt += 12;
        else if (bulletCount >= 2) fmt += 6;
        fmt += (int) Math.min(13, actionVerbCount * 2.5);
        int formattingScore = clamp(fmt);

        // Weighted Overall Score
        int overallScore = clamp((int) Math.round(
                keywordScore * 0.50 +
                formattingScore * 0.18 +
                sectionScore * 0.16 +
                quantificationScore * 0.16
        ));

        // 5. Actionable Suggestions
        List<AtsSuggestion> suggestions = new ArrayList<>();
        if (!missing.isEmpty()) {
            List<String> topMissing = missing.stream().limit(8).toList();
            suggestions.add(new AtsSuggestion(
                    "KEYWORDS", missing.size() > 5 ? "HIGH" : "MEDIUM",
                    "Add missing high-impact keywords",
                    "Consider naturally weaving these JD terms into your Skills or Experience bullets: " + String.join(", ", topMissing) + "."
            ));
        }
        if (metricMatches < 3) {
            suggestions.add(new AtsSuggestion(
                    "IMPACT", "HIGH",
                    "Quantify your achievements",
                    "Found only " + metricMatches + " measurable metric(s). Add numbers like latency reduced (%), revenue/users impacted, or throughput scaled (e.g., 'Reduced API p95 latency by 42% serving 50K+ users')."
            ));
        }
        if (!hasSummary) {
            suggestions.add(new AtsSuggestion(
                    "SECTIONS", "MEDIUM",
                    "Add a Professional Summary",
                    "A concise 2-3 line summary tailored to the target role helps both ATS parsers and hiring managers scan your fit in 6 seconds."
            ));
        }
        if (!hasSkills) {
            suggestions.add(new AtsSuggestion(
                    "SECTIONS", "HIGH",
                    "Add a dedicated Skills section",
                    "Group your core languages, frameworks, databases, and cloud tools in a plain comma-separated list for maximum ATS accuracy."
            ));
        }
        if (!hasProjects) {
            suggestions.add(new AtsSuggestion(
                    "SECTIONS", "LOW",
                    "Include a Projects section",
                    "Showcase 2-3 shipped projects with tech stack, live links, and measurable outcomes to strengthen keyword coverage."
            ));
        }
        if (!hasEmail || !hasPhone) {
            suggestions.add(new AtsSuggestion(
                    "CONTACT", "HIGH",
                    "Complete your contact header",
                    "Ensure both a professional email address and reachable phone number appear as plain text at the top of your resume."
            ));
        }
        if (!hasLinks) {
            suggestions.add(new AtsSuggestion(
                    "CONTACT", "LOW",
                    "Add LinkedIn or GitHub URL",
                    "Including clickable LinkedIn/GitHub/Portfolio URLs increases recruiter response rates."
            ));
        }
        if (wordCount < 200) {
            suggestions.add(new AtsSuggestion(
                    "LENGTH", "MEDIUM",
                    "Resume appears too brief",
                    "Only " + wordCount + " words detected. Aim for 350–750 words for 1-page resumes to provide sufficient context for ATS matching."
            ));
        } else if (wordCount > 1100) {
            suggestions.add(new AtsSuggestion(
                    "LENGTH", "LOW",
                    "Trim verbose paragraphs",
                    "Detected " + wordCount + " words. Keep bullets crisp and focused on recent, relevant impact."
            ));
        }
        if (actionVerbCount < 4) {
            suggestions.add(new AtsSuggestion(
                    "WRITING", "MEDIUM",
                    "Start bullets with strong action verbs",
                    "Replace passive phrases ('Worked on', 'Responsible for') with impactful verbs like Architected, Optimized, Scaled, Delivered, Automated."
            ));
        }

        // Cap displayed lists cleanly while preserving order
        return new AtsAnalysisResult(
                overallScore,
                keywordScore,
                formattingScore,
                quantificationScore,
                sectionScore,
                matched.stream().limit(40).toList(),
                missing.stream().limit(40).toList(),
                suggestions
        );
    }

    private Set<String> extractTargetKeywords(String jdLower) {
        Set<String> found = new LinkedHashSet<>();

        // Match known skill phrases first (prioritize longer phrases)
        List<String> sortedSkills = KNOWN_SKILLS.stream()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .toList();
        for (String skill : sortedSkills) {
            if (containsKeyword(jdLower, skill)) {
                found.add(skill);
            }
        }

        // Supplement with top TF-weighted tokens from JD if fewer than 12 known skills matched
        if (found.size() < 12) {
            Map<String, Integer> freq = new HashMap<>();
            for (String token : tokenize(jdLower)) {
                if (token.length() < 3 || STOP_WORDS.contains(token) || token.matches("^\\d+$")) continue;
                freq.merge(token, 1, Integer::sum);
            }
            freq.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .limit(18 - found.size())
                    .map(Map.Entry::getKey)
                    .forEach(found::add);
        }
        return found;
    }

    private double computeTfIdfCosine(String textA, String textB) {
        if (textA.isBlank() || textB.isBlank()) return 0.0;
        List<String> tokensA = tokenize(textA.toLowerCase(Locale.ROOT)).stream()
                .filter(t -> t.length() > 1 && !STOP_WORDS.contains(t)).toList();
        List<String> tokensB = tokenize(textB.toLowerCase(Locale.ROOT)).stream()
                .filter(t -> t.length() > 1 && !STOP_WORDS.contains(t)).toList();
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0;

        Map<String, Integer> tfA = termFreq(tokensA);
        Map<String, Integer> tfB = termFreq(tokensB);
        Set<String> vocab = new HashSet<>(tfA.keySet());
        vocab.addAll(tfB.keySet());

        double dot = 0, normA = 0, normB = 0;
        for (String term : vocab) {
            int df = (tfA.containsKey(term) ? 1 : 0) + (tfB.containsKey(term) ? 1 : 0);
            double idf = Math.log(1.0 + (2.0 / (1.0 + df))) + 1.0;
            double wA = (tfA.getOrDefault(term, 0) / (double) tokensA.size()) * idf;
            double wB = (tfB.getOrDefault(term, 0) / (double) tokensB.size()) * idf;
            dot += wA * wB;
            normA += wA * wA;
            normB += wB * wB;
        }
        if (normA == 0 || normB == 0) return 0.0;
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private Map<String, Integer> termFreq(List<String> tokens) {
        Map<String, Integer> map = new HashMap<>();
        for (String t : tokens) map.merge(t, 1, Integer::sum);
        return map;
    }

    private List<String> tokenize(String text) {
        Matcher m = Pattern.compile("[a-z0-9+#./-]+").matcher(text);
        List<String> tokens = new ArrayList<>();
        while (m.find()) {
            String tok = m.group().replaceAll("^[./-]+|[./-]+$", "");
            if (!tok.isEmpty()) tokens.add(tok);
        }
        return tokens;
    }

    private boolean containsKeyword(String haystackLower, String keyword) {
        if (keyword == null || keyword.isBlank()) return false;
        String escaped = Pattern.quote(keyword.toLowerCase(Locale.ROOT));
        Pattern p = Pattern.compile("(?<![a-z0-9])" + escaped + "(?![a-z0-9])", Pattern.CASE_INSENSITIVE);
        return p.matcher(haystackLower).find();
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private int countMatches(Pattern pattern, String input) {
        Matcher m = pattern.matcher(input);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    private int clamp(int score) {
        return Math.max(0, Math.min(100, score));
    }

    private String displayKeyword(String kw) {
        return switch (kw) {
            case "aws" -> "AWS";
            case "gcp" -> "GCP";
            case "sql" -> "SQL";
            case "jpa" -> "JPA";
            case "jwt" -> "JWT";
            case "oop" -> "OOP";
            case "nlp" -> "NLP";
            case "llm" -> "LLM";
            case "upi" -> "UPI";
            case "css" -> "CSS";
            case "html" -> "HTML";
            case "seo" -> "SEO";
            case "ci/cd" -> "CI/CD";
            case "owasp" -> "OWASP";
            case "oauth2" -> "OAuth2";
            case "pci-dss" -> "PCI-DSS";
            case "rest api" -> "REST API";
            case "rest apis" -> "REST APIs";
            case "ui/ux" -> "UI/UX";
            case "mysql" -> "MySQL";
            case "postgresql" -> "PostgreSQL";
            case "github" -> "GitHub";
            case "github actions" -> "GitHub Actions";
            case "typescript" -> "TypeScript";
            case "javascript" -> "JavaScript";
            case "tailwind css" -> "Tailwind CSS";
            case "next.js", "nextjs" -> "Next.js";
            case "node.js", "nodejs" -> "Node.js";
            default -> Arrays.stream(kw.split("\\s+"))
                    .map(w -> w.isEmpty() ? w : Character.toUpperCase(w.charAt(0)) + w.substring(1))
                    .reduce((a, b) -> a + " " + b).orElse(kw);
        };
    }
}
