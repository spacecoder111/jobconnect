package com.jobconnect;

import com.jobconnect.entity.Job;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExternalJobModelTest {

    @Test
    void externalFlagReflectsExternalUrl() {
        Job direct = new Job();
        direct.setSource("DIRECT");
        assertFalse(direct.isExternal());

        Job external = new Job();
        external.setSource("REMOTIVE");
        external.setExternalId("rem-123");
        external.setExternalUrl("https://remotive.com/remote-jobs/software-dev/123");
        external.setExternalCompanyName("Acme Global");
        assertTrue(external.isExternal());
        assertNull(external.getCompany());
        assertEquals("REMOTIVE", external.getSource());
    }
}
