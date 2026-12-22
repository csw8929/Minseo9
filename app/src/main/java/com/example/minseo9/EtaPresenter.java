package com.example.minseo9;

import java.util.Locale;

final class EtaPresenter {

    private EtaPresenter() {
    }

    static boolean isUrgent(int etaMinutes) {
        return etaMinutes >= 0 && etaMinutes <= BusMonitorService.URGENT_THRESHOLD_MINUTES;
    }

    /** 아직 울리지 않은 가장 가까운 알림 시점(분). 남은 것이 도착 알림뿐이면 -1. */
    static int nextThreshold(int etaMinutes, int[] thresholds) {
        int next = -1;
        for (int threshold : thresholds) {
            if (threshold < etaMinutes && threshold > next) {
                next = threshold;
            }
        }
        return next;
    }

    static String buildStationLine(String stationName, String format) {
        if (stationName == null || stationName.isEmpty()) {
            return "";
        }
        return String.format(Locale.KOREA, format, stationName);
    }
}
