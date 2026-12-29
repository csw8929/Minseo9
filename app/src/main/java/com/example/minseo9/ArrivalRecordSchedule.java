package com.example.minseo9;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** 평일 아침 첫차 도착 기록 시간대(5:55~6:20)와 다음 기록 알람 예약. */
final class ArrivalRecordSchedule {
    static final int START_HOUR = 5;
    static final int START_MINUTE = 55;
    static final int END_HOUR = 6;
    static final int END_MINUTE = 20;
    static final int WINDOW_START_SECONDS = (START_HOUR * 60 + START_MINUTE) * 60;
    static final int WINDOW_END_SECONDS = (END_HOUR * 60 + END_MINUTE) * 60;

    private ArrivalRecordSchedule() {
    }

    static long nextTriggerMillis(Calendar now) {
        Calendar next = (Calendar) now.clone();
        next.set(Calendar.HOUR_OF_DAY, START_HOUR);
        next.set(Calendar.MINUTE, START_MINUTE);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        while (!next.after(now) || isWeekend(next)) {
            next.add(Calendar.DAY_OF_MONTH, 1);
        }
        return next.getTimeInMillis();
    }

    static boolean isWeekend(Calendar day) {
        int dayOfWeek = day.get(Calendar.DAY_OF_WEEK);
        return dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY;
    }

    static int secondsOfDay(Calendar time) {
        return time.get(Calendar.HOUR_OF_DAY) * 3600
                + time.get(Calendar.MINUTE) * 60
                + time.get(Calendar.SECOND);
    }

    static void schedule(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }
        Intent intent = new Intent(context, ArrivalRecordReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        long triggerAt = nextTriggerMillis(Calendar.getInstance());
        boolean exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || alarmManager.canScheduleExactAlarms();
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        }
    }
}
