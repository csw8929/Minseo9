package com.example.minseo9;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BusArrivalActionReceiver extends BroadcastReceiver {
    public static final String ACTION_STOP = "com.example.minseo9.action.STOP_BUS_ARRIVAL";
    public static final String ACTION_ACK = "com.example.minseo9.action.ACK_BUS_ARRIVAL";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            return;
        }
        String action = intent.getAction();
        if (ACTION_STOP.equals(action)) {
            BusMonitorService.stop(context);
            BusArrivalNotifier.cancelAll(context);
        } else if (ACTION_ACK.equals(action)) {
            ArrivalAlarm.acknowledge(context);
            BusArrivalNotifier.cancelAll(context);
        }
    }
}
