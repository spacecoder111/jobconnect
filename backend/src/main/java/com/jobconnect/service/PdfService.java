package com.jobconnect.service;

import com.jobconnect.dto.ResumeDtos.*;
import com.jobconnect.entity.Payment;
import com.jobconnect.entity.User;
import com.jobconnect.exception.ApiException;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PdfService {

    private static final Logger log = LoggerFactory.getLogger(PdfService.class);
    private static final Color BRAND_DARK = new Color(15, 23, 42);
    private static final Color BRAND_PRIMARY = new Color(37, 99, 235);
    private static final Color TEXT_MUTED = new Color(71, 85, 105);
    private static final Color BORDER_LIGHT = new Color(203, 213, 225);

    /**
     * Validate PDF magic bytes (%PDF-).
     */
    public boolean isValidPdfBytes(byte[] bytes) {
        return bytes != null && bytes.length >= 5
                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F' && bytes[4] == '-';
    }

    /**
     * Extract selectable text from a PDF using Apache PDFBox 3.x.
     */
    public String extractTextFromPdf(byte[] pdfBytes) {
        if (!isValidPdfBytes(pdfBytes)) {
            throw ApiException.badRequest("Uploaded file is not a valid PDF document.");
        }
        try (PDDocument doc = Loader.loadPDF(pdfBytes)) {
            if (doc.isEncrypted()) {
                throw ApiException.badRequest("Password-protected PDFs cannot be parsed. Please upload an unlocked PDF.");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(doc);
            if (text == null || text.trim().length() < 20) {
                throw ApiException.badRequest("Could not extract readable text from this PDF. Please upload a text-based PDF (not a scanned image).");
            }
            return text.trim();
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            log.warn("PDFBox parsing failed: {}", e.getMessage());
            throw ApiException.badRequest("Failed to parse PDF file. Ensure the file is not corrupted.");
        }
    }

    /**
     * Convert structured resume data into plain text for ATS analysis.
     */
    public String flattenResumeToText(ResumeContent c) {
        if (c == null) return "";
        StringBuilder sb = new StringBuilder();
        appendLine(sb, c.fullName());
        appendLine(sb, c.headline());
        appendLine(sb, joinNonBlank(c.email(), c.phone(), c.location(), c.linkedinUrl(), c.githubUrl(), c.portfolioUrl()));
        if (isNotBlank(c.summary())) {
            sb.append("\nSUMMARY\n").append(c.summary()).append("\n");
        }
        if (c.skills() != null && !c.skills().isEmpty()) {
            sb.append("\nSKILLS\n").append(String.join(", ", c.skills())).append("\n");
        }
        if (c.experience() != null && !c.experience().isEmpty()) {
            sb.append("\nEXPERIENCE\n");
            for (ExperienceItem e : c.experience()) {
                appendLine(sb, joinNonBlank(e.role(), e.company(), e.location(), dateRange(e.startDate(), e.endDate(), e.current())));
                if (e.bullets() != null) {
                    for (String b : e.bullets()) {
                        if (isNotBlank(b)) sb.append("- ").append(b.trim()).append("\n");
                    }
                }
            }
        }
        if (c.projects() != null && !c.projects().isEmpty()) {
            sb.append("\nPROJECTS\n");
            for (ProjectItem p : c.projects()) {
                appendLine(sb, joinNonBlank(p.name(), p.techStack(), p.link()));
                if (p.bullets() != null) {
                    for (String b : p.bullets()) {
                        if (isNotBlank(b)) sb.append("- ").append(b.trim()).append("\n");
                    }
                }
            }
        }
        if (c.education() != null && !c.education().isEmpty()) {
            sb.append("\nEDUCATION\n");
            for (EducationItem ed : c.education()) {
                appendLine(sb, joinNonBlank(ed.degree(), ed.institution(), ed.location(), ed.graduationYear(), ed.grade()));
            }
        }
        if (c.certifications() != null && !c.certifications().isEmpty()) {
            sb.append("\nCERTIFICATIONS\n");
            for (CertificationItem cert : c.certifications()) {
                appendLine(sb, joinNonBlank(cert.name(), cert.issuer(), cert.year()));
            }
        }
        return sb.toString().trim();
    }

    /**
     * Generate a clean, single-column, ATS-compliant selectable-text PDF resume using OpenPDF.
     */
    public byte[] generateAtsResumePdf(ResumeContent c, boolean includeWatermark) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 38, 38, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font nameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 19, BRAND_DARK);
            Font headlineFont = FontFactory.getFont(FontFactory.HELVETICA, 10.5f, BRAND_PRIMARY);
            Font contactFont = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_MUTED);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, BRAND_DARK);
            Font itemTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, BRAND_DARK);
            Font itemMetaFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, TEXT_MUTED);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, new Color(30, 41, 59));

            // Header
            Paragraph name = new Paragraph(safe(c.fullName(), "Candidate Name"), nameFont);
            name.setSpacingAfter(2);
            doc.add(name);

            if (isNotBlank(c.headline())) {
                Paragraph hl = new Paragraph(c.headline(), headlineFont);
                hl.setSpacingAfter(4);
                doc.add(hl);
            }

            List<String> contactParts = new ArrayList<>();
            addIfNotBlank(contactParts, c.email());
            addIfNotBlank(contactParts, c.phone());
            addIfNotBlank(contactParts, c.location());
            addIfNotBlank(contactParts, c.linkedinUrl());
            addIfNotBlank(contactParts, c.githubUrl());
            addIfNotBlank(contactParts, c.portfolioUrl());
            if (!contactParts.isEmpty()) {
                Paragraph contact = new Paragraph(String.join("  |  ", contactParts), contactFont);
                contact.setSpacingAfter(10);
                doc.add(contact);
            }

            // Summary
            if (isNotBlank(c.summary())) {
                addSectionHeader(doc, "PROFESSIONAL SUMMARY", sectionFont);
                Paragraph summary = new Paragraph(c.summary().trim(), bodyFont);
                summary.setLeading(13.5f);
                summary.setSpacingAfter(8);
                doc.add(summary);
            }

            // Skills
            if (c.skills() != null && !c.skills().isEmpty()) {
                List<String> cleanSkills = c.skills().stream().filter(this::isNotBlank).map(String::trim).toList();
                if (!cleanSkills.isEmpty()) {
                    addSectionHeader(doc, "TECHNICAL SKILLS", sectionFont);
                    Paragraph skills = new Paragraph(String.join(", ", cleanSkills), bodyFont);
                    skills.setLeading(13.5f);
                    skills.setSpacingAfter(8);
                    doc.add(skills);
                }
            }

            // Experience
            if (c.experience() != null && !c.experience().isEmpty()) {
                addSectionHeader(doc, "EXPERIENCE", sectionFont);
                for (ExperienceItem e : c.experience()) {
                    if (!isNotBlank(e.role()) && !isNotBlank(e.company())) continue;
                    PdfPTable headerTable = new PdfPTable(new float[]{70f, 30f});
                    headerTable.setWidthPercentage(100);
                    headerTable.setSpacingBefore(3);

                    String left = safe(e.role(), "") + (isNotBlank(e.company()) ? " — " + e.company() : "");
                    PdfPCell leftCell = new PdfPCell(new Phrase(left, itemTitleFont));
                    leftCell.setBorder(Rectangle.NO_BORDER);
                    leftCell.setPadding(0);

                    PdfPCell rightCell = new PdfPCell(new Phrase(dateRange(e.startDate(), e.endDate(), e.current()), itemMetaFont));
                    rightCell.setBorder(Rectangle.NO_BORDER);
                    rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    rightCell.setPadding(0);

                    headerTable.addCell(leftCell);
                    headerTable.addCell(rightCell);
                    doc.add(headerTable);

                    if (isNotBlank(e.location())) {
                        Paragraph loc = new Paragraph(e.location(), itemMetaFont);
                        loc.setSpacingAfter(2);
                        doc.add(loc);
                    }

                    addBullets(doc, e.bullets(), bodyFont);
                }
            }

            // Projects
            if (c.projects() != null && !c.projects().isEmpty()) {
                addSectionHeader(doc, "PROJECTS", sectionFont);
                for (ProjectItem p : c.projects()) {
                    if (!isNotBlank(p.name())) continue;
                    String title = p.name() + (isNotBlank(p.techStack()) ? "  (" + p.techStack() + ")" : "");
                    Paragraph pt = new Paragraph(title, itemTitleFont);
                    pt.setSpacingBefore(3);
                    doc.add(pt);
                    if (isNotBlank(p.link())) {
                        doc.add(new Paragraph(p.link(), itemMetaFont));
                    }
                    addBullets(doc, p.bullets(), bodyFont);
                }
            }

            // Education
            if (c.education() != null && !c.education().isEmpty()) {
                addSectionHeader(doc, "EDUCATION", sectionFont);
                for (EducationItem ed : c.education()) {
                    if (!isNotBlank(ed.degree()) && !isNotBlank(ed.institution())) continue;
                    PdfPTable t = new PdfPTable(new float[]{72f, 28f});
                    t.setWidthPercentage(100);
                    t.setSpacingBefore(3);

                    String left = safe(ed.degree(), "") + (isNotBlank(ed.institution()) ? " — " + ed.institution() : "");
                    PdfPCell lc = new PdfPCell(new Phrase(left, itemTitleFont));
                    lc.setBorder(Rectangle.NO_BORDER);
                    lc.setPadding(0);

                    PdfPCell rc = new PdfPCell(new Phrase(safe(ed.graduationYear(), ""), itemMetaFont));
                    rc.setBorder(Rectangle.NO_BORDER);
                    rc.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    rc.setPadding(0);

                    t.addCell(lc);
                    t.addCell(rc);
                    doc.add(t);

                    String sub = joinNonBlank(ed.location(), isNotBlank(ed.grade()) ? "Score: " + ed.grade() : null);
                    if (isNotBlank(sub)) {
                        Paragraph sp = new Paragraph(sub, itemMetaFont);
                        sp.setSpacingAfter(3);
                        doc.add(sp);
                    }
                }
            }

            // Certifications
            if (c.certifications() != null && !c.certifications().isEmpty()) {
                addSectionHeader(doc, "CERTIFICATIONS", sectionFont);
                for (CertificationItem cert : c.certifications()) {
                    if (!isNotBlank(cert.name())) continue;
                    String line = "• " + cert.name()
                            + (isNotBlank(cert.issuer()) ? " — " + cert.issuer() : "")
                            + (isNotBlank(cert.year()) ? " (" + cert.year() + ")" : "");
                    Paragraph cp = new Paragraph(line, bodyFont);
                    cp.setSpacingAfter(2);
                    doc.add(cp);
                }
            }

            if (includeWatermark) {
                Paragraph wm = new Paragraph("Built with JobConnect Free Plan — Upgrade to Pro for watermark-free exports",
                        FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 7.5f, new Color(148, 163, 184)));
                wm.setAlignment(Element.ALIGN_CENTER);
                wm.setSpacingBefore(18);
                doc.add(wm);
            }

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed generating ATS PDF resume", e);
            throw ApiException.serviceUnavailable("Failed to generate resume PDF");
        }
    }

    /**
     * Generate a downloadable payment receipt / invoice PDF using OpenPDF.
     */
    public byte[] generateInvoicePdf(Payment payment, User user) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneId.of("Asia/Kolkata"));
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22, BRAND_PRIMARY);
            Font headingFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, BRAND_DARK);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 10, BRAND_DARK);
            Font mutedFont = FontFactory.getFont(FontFactory.HELVETICA, 9, TEXT_MUTED);

            doc.add(new Paragraph("JobConnect", titleFont));
            doc.add(new Paragraph("Payment Receipt & Tax Invoice", mutedFont));
            doc.add(Chunk.NEWLINE);

            PdfPTable meta = new PdfPTable(new float[]{50f, 50f});
            meta.setWidthPercentage(100);
            meta.addCell(noBorderCell("Invoice #: " + payment.getReceiptNumber(), headingFont));
            meta.addCell(noBorderCell("Status: " + payment.getStatus().name(), headingFont));
            meta.addCell(noBorderCell("Date: " + (payment.getPaidAt() != null ? fmt.format(payment.getPaidAt()) : fmt.format(payment.getCreatedAt())) + " IST", bodyFont));
            meta.addCell(noBorderCell("Razorpay Order: " + payment.getRazorpayOrderId(), mutedFont));
            meta.addCell(noBorderCell("Billed To: " + user.getFullName(), bodyFont));
            meta.addCell(noBorderCell("Payment ID: " + safe(payment.getRazorpayPaymentId(), "Pending"), mutedFont));
            meta.addCell(noBorderCell("Email: " + user.getEmail(), mutedFont));
            meta.addCell(noBorderCell("Currency: " + payment.getCurrency(), mutedFont));
            doc.add(meta);

            doc.add(Chunk.NEWLINE);
            doc.add(new LineSeparator(0.8f, 100, BORDER_LIGHT, Element.ALIGN_CENTER, -2));
            doc.add(Chunk.NEWLINE);

            PdfPTable table = new PdfPTable(new float[]{60f, 20f, 20f});
            table.setWidthPercentage(100);
            table.addCell(headerCell("Description"));
            table.addCell(headerCell("Duration"));
            table.addCell(headerCell("Amount (INR)"));

            String planLabel = payment.getPlanCode().name().equals("PRO_PASS_90D")
                    ? "JobConnect Pro Pass (90 Days)" : "JobConnect Pro Monthly";
            String amountStr = String.format("₹%.2f", payment.getAmountPaise() / 100.0);

            table.addCell(dataCell(planLabel, bodyFont));
            table.addCell(dataCell(payment.getPlanCode().getDurationDays() + " days", bodyFont));
            table.addCell(dataCell(amountStr, headingFont));
            doc.add(table);

            doc.add(Chunk.NEWLINE);
            Paragraph total = new Paragraph("Total Paid: " + amountStr, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, BRAND_DARK));
            total.setAlignment(Element.ALIGN_RIGHT);
            doc.add(total);

            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Thank you for upgrading to JobConnect Pro. This is a computer-generated receipt and requires no physical signature.", mutedFont));

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Failed generating invoice PDF", e);
            throw ApiException.serviceUnavailable("Failed to generate invoice PDF");
        }
    }

    private void addSectionHeader(Document doc, String title, Font font) throws DocumentException {
        Paragraph header = new Paragraph(title, font);
        header.setSpacingBefore(9);
        header.setSpacingAfter(2);
        doc.add(header);
        LineSeparator line = new LineSeparator(0.75f, 100, BORDER_LIGHT, Element.ALIGN_CENTER, -1);
        doc.add(new Chunk(line));
        doc.add(new Paragraph(" ", FontFactory.getFont(FontFactory.HELVETICA, 3)));
    }

    private void addBullets(Document doc, List<String> bullets, Font font) throws DocumentException {
        if (bullets == null) return;
        for (String b : bullets) {
            if (!isNotBlank(b)) continue;
            Paragraph p = new Paragraph("•  " + b.trim(), font);
            p.setIndentationLeft(10);
            p.setLeading(12.5f);
            p.setSpacingAfter(1.8f);
            doc.add(p);
        }
    }

    private PdfPCell noBorderCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPaddingBottom(4);
        return cell;
    }

    private PdfPCell headerCell(String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE)));
        cell.setBackgroundColor(BRAND_DARK);
        cell.setPadding(8);
        return cell;
    }

    private PdfPCell dataCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(8);
        cell.setBorderColor(BORDER_LIGHT);
        return cell;
    }

    private String dateRange(String start, String end, boolean current) {
        if (!isNotBlank(start) && !isNotBlank(end) && !current) return "";
        String s = safe(start, "");
        String e = current ? "Present" : safe(end, "");
        if (s.isEmpty()) return e;
        if (e.isEmpty()) return s;
        return s + " – " + e;
    }

    private void appendLine(StringBuilder sb, String value) {
        if (isNotBlank(value)) sb.append(value.trim()).append("\n");
    }

    private void addIfNotBlank(List<String> list, String value) {
        if (isNotBlank(value)) list.add(value.trim());
    }

    private String joinNonBlank(String... values) {
        List<String> parts = new ArrayList<>();
        for (String v : values) {
            if (isNotBlank(v)) parts.add(v.trim());
        }
        return parts.stream().collect(Collectors.joining(" | "));
    }

    private boolean isNotBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String safe(String s, String fallback) {
        return isNotBlank(s) ? s.trim() : fallback;
    }
}
