package com.jobconnect.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExternalJobTextCleanerTest {

    @Test
    void decodesNamedNumericHexAndDoubleEncodedEntities() {
        String raw = "Senior Product &amp; Growth Manager &mdash; Remote &#8217;26 &#x27;Test&#x27; &amp;amp; Co.";
        String cleaned = ExternalJobSyncService.stripHtml(raw);
        assertEquals("Senior Product & Growth Manager — Remote ’26 'Test' & Co.", cleaned);
        assertFalse(cleaned.contains("&amp;"));
        assertFalse(cleaned.contains("&mdash;"));
        assertFalse(cleaned.contains("&#"));
    }

    @Test
    void stripsHtmlTagsCleanlyWithoutGluingWords() {
        String raw = "<h2>About Us</h2><p>We build&nbsp;APIs.</p><ul><li>Java &amp; Spring</li><li>React &mdash; TypeScript</li></ul>";
        String cleaned = ExternalJobSyncService.stripHtml(raw);
        assertTrue(cleaned.contains("About Us"));
        assertTrue(cleaned.contains("We build APIs."));
        assertTrue(cleaned.contains("• Java & Spring"));
        assertTrue(cleaned.contains("• React — TypeScript"));
        assertFalse(cleaned.contains("<"));
        assertFalse(cleaned.contains(">"));
        assertFalse(cleaned.contains("&nbsp;"));
    }

    @Test
    void stripsEscapedHtmlTags() {
        String raw = "&lt;p&gt;Hello &amp; Welcome&lt;/p&gt;";
        assertEquals("Hello & Welcome", ExternalJobSyncService.stripHtml(raw));
    }
}
