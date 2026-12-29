package com.example.minseo9;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.Calendar;

public class ArrivalRecordReceiver extends BroadcastReceiver {
    private static final String TAG = "ArrivalRecordReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        ArrivalRecordSchedule.schedule(context);
        if (ArrivalRecordSchedule.isWeekend(Calendar.getInstance())) {
            return;
        }
        try {
            ContextCompat.startForegroundService(context, new Intent(context, ArrivalRecordService.class));
        } catch (RuntimeException exception) {
            Log.e(TAG, "첫차 도착 기록 서비스 시작 실패", exception);
        }
    }
}
