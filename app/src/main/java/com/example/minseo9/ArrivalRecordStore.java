package com.example.minseo9;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** 날짜별 첫차 도착 시각 기록. 최근 {@link #RETENTION_DAYS}일만 보관한다. */
final class ArrivalRecordStore {
    static final int NO_ARRIVAL = -1;
    static final int RETENTION_DAYS = 31;

    private static final String PREFS_NAME = "arrival_records";
    private static final String KEY_RECORDS = "records";
    private static final String RECORD_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = "=";

    static final class Record {
        final String date;
        final int secondsOfDay;

        Record(String date, int secondsOfDay) {
            this.date = date;
            this.secondsOfDay = secondsOfDay;
        }

        boolean arrived() {
            return secondsOfDay >= 0;
        }
    }

    private ArrivalRecordStore() {
    }

    static List<Record> parse(String stored) {
        List<Record> records = new ArrayList<>();
        if (stored == null || stored.isEmpty()) {
            return records;
        }
        for (String entry : stored.split(RECORD_SEPARATOR)) {
            String[] fields = entry.split(FIELD_SEPARATOR);
            if (fields.length != 2) {
                continue;
            }
            try {
                records.add(new Record(fields[0], Integer.parseInt(fields[1])));
            } catch (NumberFormatException exception) {
                continue;
            }
        }
        return records;
    }

    static String serialize(List<Record> records) {
        StringBuilder builder = new StringBuilder();
        for (Record record : records) {
            if (builder.length() > 0) {
                builder.append(RECORD_SEPARATOR);
            }
            builder.append(record.date).append(FIELD_SEPARATOR).append(record.secondsOfDay);
        }
        return builder.toString();
    }

    /** 같은 날짜는 덮어쓰고, cutoffDate 이전 기록은 버리고, 날짜 오름차순으로 돌려준다. */
    static List<Record> upsert(List<Record> records, Record newRecord, String cutoffDate) {
        List<Record> result = new ArrayList<>();
        boolean inserted = false;
        for (Record record : records) {
            if (record.date.compareTo(cutoffDate) < 0 || record.date.equals(newRecord.date)) {
                continue;
            }
            if (!inserted && record.date.compareTo(newRecord.date) > 0) {
                result.add(newRecord);
                inserted = true;
            }
            result.add(record);
        }
        if (!inserted) {
            result.add(newRecord);
        }
        return result;
    }

    static String dateKey(Calendar day) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(day.getTime());
    }

    static String cutoffDate(Calendar today) {
        Calendar cutoff = (Calendar) today.clone();
        cutoff.add(Calendar.DAY_OF_MONTH, -(RETENTION_DAYS - 1));
        return dateKey(cutoff);
    }

    static String formatTime(int secondsOfDay) {
        return String.format(Locale.KOREA, "%d:%02d", secondsOfDay / 3600, secondsOfDay % 3600 / 60);
    }

    static List<Record> load(Context context) {
        String cutoff = cutoffDate(Calendar.getInstance());
        List<Record> records = new ArrayList<>();
        for (Record record : parse(prefsString(context))) {
            if (record.date.compareTo(cutoff) >= 0) {
                records.add(record);
            }
        }
        return records;
    }

    static boolean hasRecord(Context context, Calendar day) {
        String date = dateKey(day);
        for (Record record : parse(prefsString(context))) {
            if (record.date.equals(date)) {
                return true;
            }
        }
        return false;
    }

    static void save(Context context, Calendar now, int secondsOfDay) {
        List<Record> updated = upsert(
                parse(prefsString(context)),
                new Record(dateKey(now), secondsOfDay),
                cutoffDate(now));
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_RECORDS, serialize(updated))
                .commit();
    }

    private static String prefsString(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_RECORDS, "");
    }
}
