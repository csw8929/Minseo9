package com.example.minseo9;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EtaPresenterTest {

    private static final String STATION_LINE = "현재 위치 · %1$s";

    @Test
    public void isUrgent_trueAtThresholdAndBelow() {
        assertTrue(EtaPresenter.isUrgent(3));
        assertTrue(EtaPresenter.isUrgent(0));
    }

    @Test
    public void isUrgent_falseAboveThreshold() {
        assertFalse(EtaPresenter.isUrgent(4));
        assertFalse(EtaPresenter.isUrgent(15));
    }

    @Test
    public void isUrgent_falseForNegativeEta() {
        assertFalse(EtaPresenter.isUrgent(-1));
    }

    @Test
    public void buildStationLine_knownStationName_formatsLine() {
        String line = EtaPresenter.buildStationLine("동천동현대홈타운2차아파트", STATION_LINE);
        assertEquals("현재 위치 · 동천동현대홈타운2차아파트", line);
    }

    @Test
    public void buildStationLine_emptyStationName_returnsEmpty() {
        assertEquals("", EtaPresenter.buildStationLine("", STATION_LINE));
    }

    @Test
    public void buildStationLine_nullStationName_returnsEmpty() {
        assertEquals("", EtaPresenter.buildStationLine(null, STATION_LINE));
    }
}
