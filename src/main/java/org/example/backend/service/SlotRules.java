package org.example.backend.service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** The clinic's scheduling rules: Monday to Friday, 30-minute slots from 8:00 to 16:00 (16 slots a day). */
public final class SlotRules {
    public static final LocalTime FIRST_START = LocalTime.of(8, 0);
    public static final LocalTime LAST_START = LocalTime.of(15, 30);
    public static final int SLOT_MINUTES = 30;

    private SlotRules() {
    }

    public static boolean isValid(LocalDateTime slot) {
        if (slot == null) return false;
        DayOfWeek day = slot.getDayOfWeek();
        if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) return false;
        LocalTime t = slot.toLocalTime();
        if (t.getSecond() != 0 || t.getNano() != 0) return false;
        if (t.getMinute() % SLOT_MINUTES != 0) return false;
        return !t.isBefore(FIRST_START) && !t.isAfter(LAST_START);
    }

    /** The 16 start times of a working day. */
    public static List<LocalTime> dayStartTimes() {
        List<LocalTime> times = new ArrayList<>();
        for (LocalTime t = FIRST_START; !t.isAfter(LAST_START); t = t.plusMinutes(SLOT_MINUTES)) {
            times.add(t);
        }
        return times;
    }
}
