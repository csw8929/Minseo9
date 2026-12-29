package com.example.minseo9;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.util.Calendar;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** 평일 5:55~6:20 사이 정류장에 처음 도착하는 6900의 도착 시각을 기록하고 스스로 종료한다. */
public class ArrivalRecordService extends Service {
    private static final String TAG = "ArrivalRecordService";
    private static final String CHANNEL_ID = "arrival_record";
    private static final int NOTIFICATION_ID = 1002;
    private static final long POLL_INTERVAL_SECONDS = 20;
    private static final long WAKE_LOCK_TIMEOUT_MS = TimeUnit.MINUTES.toMillis(30);

    private final GbisArrivalClient arrivalClient = new GbisArrivalClient();
    private ScheduledExecutorService executorService;
    private PowerManager.WakeLock wakeLock;
    private int previousEta = -1;
    private String previousPlate = "";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForegroundWithNotification();
        if (executorService == null) {
            acquireWakeLock();
            executorService = Executors.newSingleThreadScheduledExecutor();
            executorService.scheduleWithFixedDelay(this::poll, 0, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (executorService != null) {
            executorService.shutdownNow();
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            wakeLock.release();
        }
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void poll() {
        try {
            Calendar now = Calendar.getInstance();
            if (ArrivalRecordStore.hasRecord(this, now)) {
                finish();
                return;
            }
            int nowSeconds = ArrivalRecordSchedule.secondsOfDay(now);
            if (nowSeconds > ArrivalRecordSchedule.WINDOW_END_SECONDS) {
                ArrivalRecordStore.save(this, now, ArrivalRecordStore.NO_ARRIVAL);
                finish();
                return;
            }

            GbisArrivalClient.Arrival arrival = arrivalClient.fetchArrival(
                    BusMonitorService.STATION_ID, BusMonitorService.ROUTE_ID);
            int eta = arrival.predictTime(BusMonitorService.VEHICLE_FIRST);
            String plate = arrival.plateNo(BusMonitorService.VEHICLE_FIRST);
            if (FirstArrivalDetector.hasArrived(previousEta, previousPlate, eta, plate)) {
                ArrivalRecordStore.save(this, now, nowSeconds);
                finish();
                return;
            }
            previousEta = eta;
            previousPlate = plate;
        } catch (IOException exception) {
            Log.e(TAG, "도착 정보 조회 실패", exception);
        } catch (RuntimeException exception) {
            Log.e(TAG, "도착 기록 처리 중 오류", exception);
        }
    }

    private void finish() {
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void startForegroundWithNotification() {
        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "첫차 도착 기록", NotificationManager.IMPORTANCE_MIN);
            channel.setDescription("평일 아침 6900번 첫차 도착 시각을 기록");
            notificationManager.createNotificationChannel(channel);
        }
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_bus)
                .setColor(ContextCompat.getColor(this, R.color.accent))
                .setContentTitle("6900번 첫차 도착 시각 기록 중")
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
    }

    private void acquireWakeLock() {
        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        if (powerManager == null) {
            return;
        }
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Minseo9:ArrivalRecord");
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
    }
}
