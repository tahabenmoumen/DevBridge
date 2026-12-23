package com.devbridge.metier.services;

import com.devbridge.metier.entities.OpportunityOffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.InputStream;
import java.net.URI;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AtsCvAgent {

    private static final List<String> SKILL_KEYWORDS = List.of(
            "java", "javafx", "spring", "spring boot", "hibernate", "jpa", "sql", "postgresql",
            "mysql", "mongodb", "api", "rest", "backend", "frontend", "html", "css", "javascript",
            "typescript", "react", "angular", "vue", "python", "data", "analytics", "dashboard",
            "power bi", "machine learning", "ai", "devops", "docker", "git", "github", "testing",
            "junit", "figma", "ui", "ux", "mobile", "android", "ios"
    );

    public AtsCvAnalysis analyze(String cvReference, OpportunityOffer offer) {
        try {
            String text = extractText(cvReference);
            if (text.isBlank()) {
                return unavailable("The CV text could not be extracted from this PDF.");
            }
            return analyzeText(text, offer);
        } catch (Exception e) {
            return unavailable("The ATS agent could not read this CV. Check that the PDF is accessible.");
        }
    }

    private AtsCvAnalysis analyzeText(String text, OpportunityOffer offer) {
        String normalized = text.toLowerCase(Locale.ROOT);
        Set<String> skills = new LinkedHashSet<>();
        for (String skill : SKILL_KEYWORDS) {
            if (normalized.contains(skill)) {
                skills.add(skill);
            }
        }

        List<String> requirements = offerRequirements(offer);
        List<String> matched = requirements.stream()
                .filter(requirement -> containsRequirement(normalized, requirement))
                .limit(6)
                .toList();
        List<String> missing = requirements.stream()
                .filter(requirement -> !containsRequirement(normalized, requirement))
                .limit(5)
                .toList();

        int score = Math.min(98, Math.max(20,
                25 + matched.size() * 12 + Math.min(skills.size(), 6) * 2 + experienceBonus(normalized)
        ));
        String recommendation = recommendation(score);
        String recommendationReason = recommendationReason(score, matched, missing);
        String summary = buildSummary(text, skills, matched, offer);
        List<String> strengths = strengths(skills, matched, offer);
        List<String> risks = risks(missing, normalized, offer);
        return new AtsCvAnalysis(
                score,
                recommendation,
                recommendationReason,
                summary,
                requirements,
                matched,
                missing,
                List.copyOf(skills),
                strengths,
                risks
        );
    }

    private String extractText(String reference) throws Exception {
        URI uri = toUri(reference);
        try (PDDocument document = "file".equalsIgnoreCase(uri.getScheme())
                ? PDDocument.load(Paths.get(uri).toFile())
                : loadRemote(uri)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private PDDocument loadRemote(URI uri) throws Exception {
        try (InputStream inputStream = uri.toURL().openStream()) {
            return PDDocument.load(inputStream);
        }
    }

    private URI toUri(String reference) {
        String clean = reference == null ? "" : reference.trim();
        if (clean.startsWith("file:") || clean.startsWith("http://") || clean.startsWith("https://")) {
            return URI.create(clean);
        }
        return Paths.get(clean).toUri();
    }

    private List<String> offerRequirements(OpportunityOffer offer) {
        String source = String.join(" ",
                safe(offer.getTitle()),
                safe(offer.getCategory()),
                safe(offer.getDescription()),
                safe(offer.getWorkMode())
        ).toLowerCase(Locale.ROOT);
        Set<String> requirements = new LinkedHashSet<>();
        for (String skill : SKILL_KEYWORDS) {
            if (source.contains(skill)) {
                requirements.add(skill);
            }
        }
        for (String token : source.split("[^a-z0-9+#.]+")) {
            if (token.length() >= 3 && !isStopWord(token) && requirements.size() < 10) {
                requirements.add(token);
            }
        }
        return List.copyOf(requirements);
    }

    private boolean containsRequirement(String cvText, String requirement) {
        if (cvText.contains(requirement)) {
            return true;
        }
        return switch (requirement) {
            case "spring boot" -> cvText.contains("spring");
            case "postgresql" -> cvText.contains("sql") || cvText.contains("database");
            case "power bi" -> cvText.contains("bi") || cvText.contains("dashboard") || cvText.contains("reporting");
            case "machine learning" -> cvText.contains("ml") || cvText.contains("ai") || cvText.contains("model");
            case "javafx" -> cvText.contains("java") && (cvText.contains("desktop") || cvText.contains("ui"));
            default -> false;
        };
    }

    private String buildSummary(String text, Set<String> skills, List<String> matched, OpportunityOffer offer) {
        String profile = text.lines()
                .map(String::trim)
                .filter(line -> line.length() > 28)
                .findFirst()
                .orElse("The CV presents a candidate profile with technical and project experience.");
        return shorten(profile, 180)
                + " ATS fit for " + offer.getTitle() + " is based on "
                + (matched.isEmpty() ? "limited explicit overlap" : "visible overlap in " + String.join(", ", matched))
                + ". Detected skills: " + (skills.isEmpty() ? "not enough explicit skills found" : String.join(", ", skills.stream().limit(6).toList())) + ".";
    }

    private List<String> strengths(Set<String> skills, List<String> matched, OpportunityOffer offer) {
        List<String> values = new ArrayList<>();
        if (!matched.isEmpty()) {
            values.add("CV matches this offer requirements: " + String.join(", ", matched));
        }
        if (!skills.isEmpty()) {
            values.add("Relevant skills detected for " + offer.getTitle() + ": " + String.join(", ", skills.stream().limit(7).toList()));
        }
        if (values.isEmpty()) {
            values.add("The CV is readable, but explicit alignment with this offer is limited.");
        }
        return values;
    }

    private List<String> risks(List<String> missing, String normalized, OpportunityOffer offer) {
        List<String> values = new ArrayList<>();
        if (!missing.isEmpty()) {
            values.add("Missing for this offer (" + offer.getTitle() + "): " + String.join(", ", missing));
        }
        if (!normalized.contains("project") && !normalized.contains("experience") && !normalized.contains("stage")) {
            values.add("Professional or project experience is not clearly visible.");
        }
        if (!normalized.contains("github") && !normalized.contains("portfolio")) {
            values.add("Portfolio/GitHub evidence is not clearly visible.");
        }
        return values.isEmpty() ? List.of("No major ATS risk detected from the CV text.") : values;
    }

    private int experienceBonus(String normalized) {
        int bonus = 0;
        if (normalized.contains("experience") || normalized.contains("project") || normalized.contains("stage")) {
            bonus += 8;
        }
        if (normalized.contains("github") || normalized.contains("portfolio")) {
            bonus += 5;
        }
        return bonus;
    }

    private String recommendation(int score) {
        if (score >= 75) {
            return "Recommended";
        }
        if (score >= 55) {
            return "Maybe";
        }
        return "Not recommended";
    }

    private String recommendationReason(int score, List<String> matched, List<String> missing) {
        if (score >= 75) {
            return "This CV shows enough overlap with the offer requirements to continue the process.";
        }
        if (score >= 55) {
            return "This CV has partial overlap. Review the weak points before making a final decision.";
        }
        return "This CV does not show enough evidence for the main offer requirements. Missing: "
                + (missing.isEmpty() ? "key project evidence" : String.join(", ", missing.stream().limit(4).toList()));
    }

    private AtsCvAnalysis unavailable(String reason) {
        return new AtsCvAnalysis(0, "Not recommended", reason, reason, List.of(), List.of(), List.of(), List.of(), List.of(), List.of("CV analysis unavailable."));
    }

    private boolean isStopWord(String token) {
        return Set.of("and", "the", "for", "with", "you", "your", "this", "that", "dans", "avec",
                "pour", "les", "des", "une", "stage", "offer", "project").contains(token);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String shorten(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength - 3) + "...";
    }
}
