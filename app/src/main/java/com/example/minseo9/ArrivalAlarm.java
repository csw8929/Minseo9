package com.example.minseo9;

import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * 임계값/도착 알림이 울린 뒤 사용자가 확인을 누를 때까지 반복되는 진동.
 * 프로세스가 죽으면 시스템이 진동을 끊으므로 상태는 메모리에만 둔다.
 */
final class ArrivalAlarm {
    static final String ACTION_ALARM_CHANGED = "com.example.minseo9.ACTION_ALARM_CHANGED";

    private static final long[] VIBRATION_PATTERN = {0, 700, 500};
    private static final int REPEAT_FROM_START = 0;

    private static volatile String pendingTitle;

    private ArrivalAlarm() {
    }

    static String pendingTitle() {
        return pendingTitle;
    }

    static void start(Context context, String title) {
        pendingTitle = title;
        Vibrator vibrator = vibrator(context);
        if (vibrator != null && vibrator.hasVibrator()) {
            AudioAttributes alarmAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                        VibrationEffect.createWaveform(VIBRATION_PATTERN, REPEAT_FROM_START),
                        alarmAttributes);
            } else {
                vibrator.vibrate(VIBRATION_PATTERN, REPEAT_FROM_START, alarmAttributes);
            }
        }
        notifyChanged(context);
    }

    static void acknowledge(Context context) {
        if (pendingTitle == null) {
            return;
        }
        pendingTitle = null;
        Vibrator vibrator = vibrator(context);
        if (vibrator != null) {
            vibrator.cancel();
        }
        notifyChanged(context);
    }

    private static Vibrator vibrator(Context context) {
        return (Vibrator) context.getApplicationContext().getSystemService(Context.VIBRATOR_SERVICE);
    }

    private static void notifyChanged(Context context) {
        Intent intent = new Intent(ACTION_ALARM_CHANGED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }
}
