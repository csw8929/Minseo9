package com.example.minseo9;

/**
 * 가장 가까운 차량(1번 슬롯)의 연속된 두 조회 결과로 정류장 도착 여부를 판정한다.
 * GBIS는 도착 순간 ETA 0을 주지 않고 차량이 슬롯에서 빠지는 경우가 많아, 직전에 임박했던
 * 차량이 다른 차량으로 바뀌었는지를 함께 본다.
 */
final class FirstArrivalDetector {
    static final int CLOSE_ETA_MINUTES = 2;
    static final int ETA_JUMP_MINUTES = 3;

    private FirstArrivalDetector() {
    }

    static boolean hasArrived(int previousEta, String previousPlate, int eta, String plate) {
        if (eta == 0) {
            return true;
        }
        if (previousEta < 0 || previousEta > CLOSE_ETA_MINUTES) {
            return false;
        }
        if (eta < 0) {
            return true;
        }
        boolean platesKnown = previousPlate != null && !previousPlate.isEmpty()
                && plate != null && !plate.isEmpty();
        if (platesKnown) {
            return !previousPlate.equals(plate);
        }
        return eta >= previousEta + ETA_JUMP_MINUTES;
    }
}
