package com.example.minseo9;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.GregorianCalendar;
import java.util.List;

public class ArrivalRecordStoreTest {

    private static ArrivalRecordStore.Record record(String date, int seconds) {
        return new ArrivalRecordStore.Record(date, seconds);
    }

    @Test
    public void parse_emptyOrNull_returnsEmptyList() {
        assertTrue(ArrivalRecordStore.parse("").isEmpty());
        assertTrue(ArrivalRecordStore.parse(null).isEmpty());
    }

    @Test
    public void serializeThenParse_roundTrips() {
        List<ArrivalRecordStore.Record> parsed = ArrivalRecordStore.parse(
                "2026-12-28=22020;2026-12-29=-1");
        assertEquals(2, parsed.size());
        assertEquals("2026-12-28", parsed.get(0).date);
        assertEquals(22020, parsed.get(0).secondsOfDay);
        assertTrue(parsed.get(0).arrived());
        assertFalse(parsed.get(1).arrived());
        assertEquals("2026-12-28=22020;2026-12-29=-1", ArrivalRecordStore.serialize(parsed));
    }

    @Test
    public void parse_skipsMalformedEntries() {
        List<ArrivalRecordStore.Record> parsed = ArrivalRecordStore.parse(
                "garbage;2026-12-28=abc;2026-12-29=22000");
        assertEquals(1, parsed.size());
        assertEquals("2026-12-29", parsed.get(0).date);
    }

    @Test
    public void upsert_appendsNewDateInOrder() {
        List<ArrivalRecordStore.Record> result = ArrivalRecordStore.upsert(
                ArrivalRecordStore.parse("2026-12-24=22000;2026-12-28=22100"),
                record("2026-12-29", 22200), "2026-11-29");
        assertEquals("2026-12-24=22000;2026-12-28=22100;2026-12-29=22200",
                ArrivalRecordStore.serialize(result));
    }

    @Test
    public void upsert_replacesSameDate() {
        List<ArrivalRecordStore.Record> result = ArrivalRecordStore.upsert(
                ArrivalRecordStore.parse("2026-12-28=22100;2026-12-29=-1"),
                record("2026-12-29", 22200), "2026-11-29");
        assertEquals("2026-12-28=22100;2026-12-29=22200", ArrivalRecordStore.serialize(result));
    }

    @Test
    public void upsert_dropsRecordsBeforeCutoff() {
        List<ArrivalRecordStore.Record> result = ArrivalRecordStore.upsert(
                ArrivalRecordStore.parse("2026-11-27=22000;2026-11-30=22100"),
                record("2026-12-29", 22200), "2026-11-29");
        assertEquals("2026-11-30=22100;2026-12-29=22200", ArrivalRecordStore.serialize(result));
    }

    @Test
    public void cutoffDate_keepsThirtyOneDaysIncludingToday() {
        assertEquals("2026-11-29",
                ArrivalRecordStore.cutoffDate(new GregorianCalendar(2026, 11, 29, 6, 0)));
    }

    @Test
    public void formatTime_dropsSeconds() {
        assertEquals("6:07", ArrivalRecordStore.formatTime(6 * 3600 + 7 * 60 + 40));
        assertEquals("5:55", ArrivalRecordStore.formatTime(ArrivalRecordSchedule.WINDOW_START_SECONDS));
    }
}
