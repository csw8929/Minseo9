package com.example.minseo9;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

public final class BusArrivalNotifier {
    public static final String CHANNEL_ID = "bus_arrival_watch_v2";
    private static final int NOTIFICATION_ID_BASE = 2000;
    private static final int ARRIVAL_NOTIFICATION_ID = NOTIFICATION_ID_BASE + 99;

    private static final String CHANNEL_NAME = "버스 도착 알림";

    private final Context context;

    public BusArrivalNotifier(Context context) {
        this.context = context.getApplicationContext();
        ensureChannel();
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("6900번 버스 도착 단계별 알림");
        ch.enableVibration(true);
        nm.createNotificationChannel(ch);
    }

    public void notifyThreshold(int threshold, String body) {
        String title = "6900번 " + threshold + "분 전입니다";

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
                context, 0, openApp,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Intent stopIntent = new Intent(context, BusArrivalActionReceiver.class);
        stopIntent.setAction(BusArrivalActionReceiver.ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getBroadcast(
                context, 1, stopIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_bus)
                .setColor(ContextCompat.getColor(context, R.color.accent))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(contentPi)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDeleteIntent(ackPendingIntent())
                .addAction(0, "확인", ackPendingIntent())
                .addAction(0, "추적 중지", stopPi);

        ArrivalAlarm.start(context, title);
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) {
            return;
        }
        nm.notify(notificationId(threshold), builder.build());
    }

    public void notifyArrival(String body) {
        String title = "6900번 버스가 도착했습니다";

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentPi = PendingIntent.getActivity(
                context, 0, openApp,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_bus)
                .setColor(ContextCompat.getColor(context, R.color.accent))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(contentPi)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setDeleteIntent(ackPendingIntent())
                .addAction(0, "확인", ackPendingIntent());

        ArrivalAlarm.start(context, title);
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) {
            return;
        }
        nm.notify(ARRIVAL_NOTIFICATION_ID, builder.build());
    }

    private PendingIntent ackPendingIntent() {
        Intent ackIntent = new Intent(context, BusArrivalActionReceiver.class);
        ackIntent.setAction(BusArrivalActionReceiver.ACTION_ACK);
        return PendingIntent.getBroadcast(
                context, 2, ackIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static void cancelThresholdNotifications(Context context) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) {
            return;
        }
        for (int threshold : BusMonitorService.THRESHOLDS) {
            nm.cancel(notificationId(threshold));
        }
    }

    public static void cancelAll(Context context) {
        cancelThresholdNotifications(context);
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.cancel(ARRIVAL_NOTIFICATION_ID);
        }
    }

    private static int notificationId(int threshold) {
        return NOTIFICATION_ID_BASE + threshold;
    }
}
