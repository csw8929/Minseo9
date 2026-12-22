package com.example.minseo9;

import java.util.Locale;

final class EtaPresenter {

    private EtaPresenter() {
    }

    static boolean isUrgent(int etaMinutes) {
        return etaMinutes >= 0 && etaMinutes <= BusMonitorService.URGENT_THRESHOLD_MINUTES;
    }

    static String buildStationLine(String stationName, String format) {
        if (stationName == null || stationName.isEmpty()) {
            return "";
        }
        return String.format(Locale.KOREA, format, stationName);
    }
}
