package org.example.backend.service;

import org.example.Objects.Role;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotRulesTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 30);

    @Test
    void acceptsHalfHourSlotsFromEightToHalfPastThree() {
        assertTrue(SlotRules.isValid(MONDAY.atTime(8, 0)));
        assertTrue(SlotRules.isValid(MONDAY.atTime(15, 30)));
        assertTrue(SlotRules.isValid(MONDAY.plusDays(4).atTime(10, 0)));
    }

    @Test
    void rejectsOutsideHoursOffGridAndWeekends() {
        assertFalse(SlotRules.isValid(MONDAY.atTime(7, 30)));
        assertFalse(SlotRules.isValid(MONDAY.atTime(16, 0)));
        assertFalse(SlotRules.isValid(MONDAY.atTime(9, 15)));
        assertFalse(SlotRules.isValid(MONDAY.plusDays(5).atTime(9, 0)));
    }

    @Test
    void aWorkingDayHasSixteenSlots() {
        assertEquals(16, SlotRules.dayStartTimes().size());
    }

    @Test
    void onlyAPatientMayEditTheirProfile() {
        ProfileService profile = new ProfileService(null);
        assertEquals("not allowed", profile.updatePatient(new SessionContext(Role.DOCTOR, 1), "A", "1", "b", "c"));
        assertEquals("invalid phone", profile.updatePatient(new SessionContext(Role.PATIENT, 1), "A", "abc", "b", "c"));
        assertEquals("all fields required", profile.updatePatient(new SessionContext(Role.PATIENT, 1), "", "1", "b", "c"));
    }
}
