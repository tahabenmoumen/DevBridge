package com.devbridge.metier.services;

import com.devbridge.metier.entities.OpportunityOffer;
import com.devbridge.metier.entities.UserAccount;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AtsCvAgentTest {

    @TempDir
    Path tempDir;

    @Test
    void analyzeReadsPdfAndHighlightsMatchedOfferRequirements() throws IOException {
        Path cv = tempDir.resolve("cv.pdf");
        createPdf(cv, "Java backend developer with Spring Boot, PostgreSQL, REST API, "
                + "dashboard project experience, GitHub portfolio, and testing practice.");

        AtsCvAnalysis analysis = new AtsCvAgent().analyze(
                cv.toUri().toString(),
                javaBackendOffer()
        );

        assertEquals("Recommended", analysis.recommendation());
        assertTrue(analysis.score() >= 75);
        assertTrue(analysis.detectedSkills().contains("java"));
        assertTrue(analysis.detectedSkills().contains("spring boot"));
        assertTrue(analysis.matchedRequirements().contains("postgresql"));
        assertTrue(analysis.summary().contains("Detected skills"));
    }

    private void createPdf(Path path, String text) throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(PDType1Font.HELVETICA, 12);
                content.newLineAtOffset(50, 720);
                content.showText(text);
                content.endText();
            }
            document.save(path.toFile());
        }
    }

    private OpportunityOffer javaBackendOffer() {
        return OpportunityOffer.create(
                company(),
                OpportunityOffer.TYPE_PROJECT,
                "Java Spring Boot Backend Dashboard",
                "Backend",
                "3 months",
                "Remote",
                "Build REST API services with Java, Spring Boot, PostgreSQL, dashboard reporting, and testing."
        );
    }

    private UserAccount company() {
        return UserAccount.company(
                "Acme Tech",
                "Rabat",
                "company@example.com",
                "hash",
                "IT"
        );
    }
}
