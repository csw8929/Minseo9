package com.example.minseo9;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Calendar;
import java.util.GregorianCalendar;

public class ArrivalRecordScheduleTest {

    private static Calendar at(int year, int month, int day, int hour, int minute) {
        return new GregorianCalendar(year, month - 1, day, hour, minute, 0);
    }

    private static void assertNext(Calendar expected, Calendar now) {
        assertEquals(expected.getTimeInMillis(), ArrivalRecordSchedule.nextTriggerMillis(now));
    }

    @Test
    public void weekdayBeforeStart_triggersSameDay() {
        assertNext(at(2026, 12, 29, 5, 55), at(2026, 12, 29, 5, 0));
    }

    @Test
    public void weekdayExactlyAtStart_triggersNextDay() {
        assertNext(at(2026, 12, 30, 5, 55), at(2026, 12, 29, 5, 55));
    }

    @Test
    public void weekdayAfterStart_triggersNextDay() {
        assertNext(at(2026, 12, 30, 5, 55), at(2026, 12, 29, 9, 0));
    }

    @Test
    public void fridayAfterStart_skipsWeekendToMonday() {
        assertNext(at(2027, 1, 4, 5, 55), at(2027, 1, 1, 6, 0));
    }

    @Test
    public void saturdayAndSunday_triggerMonday() {
        assertNext(at(2027, 1, 4, 5, 55), at(2027, 1, 2, 4, 0));
        assertNext(at(2027, 1, 4, 5, 55), at(2027, 1, 3, 23, 0));
    }

    @Test
    public void secondsOfDay_matchesWindowConstants() {
        assertEquals(ArrivalRecordSchedule.WINDOW_START_SECONDS,
                ArrivalRecordSchedule.secondsOfDay(at(2026, 12, 29, 5, 55)));
        assertEquals(ArrivalRecordSchedule.WINDOW_END_SECONDS,
                ArrivalRecordSchedule.secondsOfDay(at(2026, 12, 29, 6, 20)));
    }
}
