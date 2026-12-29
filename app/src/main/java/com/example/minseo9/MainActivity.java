package com.example.minseo9;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.IOException;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int HERO_NUMBER_FADE_MS = 120;
    private static final int PULSE_CYCLE_MS = 800;
    private static final float PULSE_MIN_ALPHA = 0.3f;
    private static final float DISABLED_BUTTON_ALPHA = 0.5f;
    private static final float STALE_NUMBER_ALPHA = 0.4f;
    private static final int ALARM_PANEL_FADE_MS = 150;
    private static final long PREVIEW_RETRY_DELAY_MS = TimeUnit.SECONDS.toMillis(15);
    private static final long PREVIEW_REFRESH_INTERVAL_MS = TimeUnit.SECONDS.toMillis(20);
    private static final long LAST_UPDATED_TICK_MS = TimeUnit.SECONDS.toMillis(10);

    private View pulseDot;
    private View monitoringBadge;
    private TextView idleText;
    private View heroContent;
    private View heroNumberRow;
    private TextView heroNumberText;
    private TextView heroUnitText;
    private TextView arrivalTimeText;
    private TextView locationValueText;
    private TextView seatValueText;
    private View stationRow;
    private TextView stationNameText;
    private TextView nextAlarmText;
    private View alarmPanel;
    private TextView alarmTitleText;
    private View alarmStopButton;
    private View controlsPanel;
    private TextView lastUpdatedText;
    private RadioGroup vehicleRadioGroup;
    private Button startButton;
    private Button stopButton;
    private AlertDialog batteryOptimizationDialog;
    private ObjectAnimator pulseAnimator;
    private Integer lastDisplayedEta;
    private final GbisArrivalClient arrivalClient = new GbisArrivalClient();
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    private final Handler retryHandler = new Handler(Looper.getMainLooper());
    private final Handler lastUpdatedTickHandler = new Handler(Looper.getMainLooper());
    private final Runnable lastUpdatedTick = new Runnable() {
        @Override
        public void run() {
            updateLastUpdatedText();
            lastUpdatedTickHandler.postDelayed(this, LAST_UPDATED_TICK_MS);
        }
    };
    private boolean isStarted;
    private boolean previewFetchInFlight;
    private Long lastFetchSuccessAtMillis;
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    checkBatteryOptimizationThenStart();
                } else {
                    Toast.makeText(this, R.string.notification_permission_needed, Toast.LENGTH_SHORT).show();
                }
            });

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (ArrivalAlarm.ACTION_ALARM_CHANGED.equals(intent.getAction())) {
                updateMonitoringUi();
                return;
            }
            String status = intent.getStringExtra(BusMonitorService.EXTRA_STATUS);
            int etaMinutes = intent.getIntExtra(BusMonitorService.EXTRA_ETA_MINUTES, -1);
            int locationNo = intent.getIntExtra(BusMonitorService.EXTRA_LOCATION_NO, -1);
            int seatCount = intent.getIntExtra(BusMonitorService.EXTRA_SEAT_COUNT, -1);
            String stationName = intent.getStringExtra(BusMonitorService.EXTRA_STATION_NAME);
            long updatedAt = intent.getLongExtra(BusMonitorService.EXTRA_UPDATED_AT, -1L);
            if (updatedAt > 0) {
                lastFetchSuccessAtMillis = updatedAt;
                updateLastUpdatedText();
            }
            if (intent.getBooleanExtra(BusMonitorService.EXTRA_FINISHED, false)) {
                if (ArrivalAlarm.pendingTitle() == null) {
                    Toast.makeText(MainActivity.this, status, Toast.LENGTH_LONG).show();
                }
                updateMonitoringUi();
                refreshArrivalPreview(false);
                return;
            }
            boolean failedPoll = updatedAt <= 0;
            if (!failedPoll || lastDisplayedEta == null) {
                renderEta(etaMinutes, locationNo, seatCount, stationName,
                        failedPoll ? getString(R.string.monitor_fetch_failed) : status);
            }
            updateMonitoringUi();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        pulseDot = findViewById(R.id.pulseDot);
        monitoringBadge = findViewById(R.id.monitoringBadge);
        idleText = findViewById(R.id.idleText);
        heroContent = findViewById(R.id.heroContent);
        heroNumberRow = findViewById(R.id.heroNumberRow);
        heroNumberText = findViewById(R.id.heroNumberText);
        heroUnitText = findViewById(R.id.heroUnitText);
        arrivalTimeText = findViewById(R.id.arrivalTimeText);
        locationValueText = findViewById(R.id.locationValueText);
        seatValueText = findViewById(R.id.seatValueText);
        stationRow = findViewById(R.id.stationRow);
        stationNameText = findViewById(R.id.stationNameText);
        alarmPanel = findViewById(R.id.alarmPanel);
        alarmTitleText = findViewById(R.id.alarmTitleText);
        alarmStopButton = findViewById(R.id.alarmStopButton);
        nextAlarmText = findViewById(R.id.nextAlarmText);
        controlsPanel = findViewById(R.id.controlsPanel);
        lastUpdatedText = findViewById(R.id.lastUpdatedText);
        vehicleRadioGroup = findViewById(R.id.vehicleRadioGroup);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);

        int selectedVehicle = BusMonitorService.getSelectedVehicle(this);
        vehicleRadioGroup.check(selectedVehicle == BusMonitorService.VEHICLE_SECOND
                ? R.id.secondVehicleRadio
                : R.id.firstVehicleRadio);
        vehicleRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            int vehicleIndex = checkedId == R.id.secondVehicleRadio
                    ? BusMonitorService.VEHICLE_SECOND
                    : BusMonitorService.VEHICLE_FIRST;
            BusMonitorService.setSelectedVehicle(this, vehicleIndex);
            if (BusMonitorService.isMonitoringActive(this)) {
                BusMonitorService.switchTarget(this);
            } else {
                refreshArrivalPreview();
            }
        });
        startButton.setOnClickListener(view -> requestNotificationPermissionOrStart());
        stopButton.setOnClickListener(view -> stopMonitoring());
        findViewById(R.id.historyButton).setOnClickListener(
                view -> startActivity(new Intent(this, HistoryActivity.class)));
        ArrivalRecordSchedule.schedule(this);
        alarmStopButton.setOnClickListener(view -> stopMonitoring());
        findViewById(R.id.ackButton).setOnClickListener(view -> {
            ArrivalAlarm.acknowledge(this);
            BusArrivalNotifier.cancelAll(this);
            updateMonitoringUi();
        });
        updateMonitoringUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        isStarted = true;
        IntentFilter filter = new IntentFilter(BusMonitorService.ACTION_STATUS);
        filter.addAction(ArrivalAlarm.ACTION_ALARM_CHANGED);
        ContextCompat.registerReceiver(this, statusReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
        updateMonitoringUi();
        updateLastUpdatedText();
        lastUpdatedTickHandler.postDelayed(lastUpdatedTick, LAST_UPDATED_TICK_MS);
        if (BusMonitorService.isMonitoringActive(this)) {
            BusMonitorService.refreshNow(this);
        } else {
            refreshArrivalPreview();
        }
    }

    @Override
    protected void onStop() {
        isStarted = false;
        unregisterReceiver(statusReceiver);
        retryHandler.removeCallbacksAndMessages(null);
        lastUpdatedTickHandler.removeCallbacksAndMessages(null);
        if (batteryOptimizationDialog != null) {
            batteryOptimizationDialog.dismiss();
            batteryOptimizationDialog = null;
        }
        stopPulseAnimation();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        executorService.shutdownNow();
        super.onDestroy();
    }

    private void requestNotificationPermissionOrStart() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            checkBatteryOptimizationThenStart();
            return;
        }

        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void checkBatteryOptimizationThenStart() {
        PowerManager powerManager = (PowerManager) getSystemService(POWER_SERVICE);
        boolean ignoringOptimizations = powerManager != null
                && powerManager.isIgnoringBatteryOptimizations(getPackageName());
        if (ignoringOptimizations) {
            validateAndStartMonitoring();
            return;
        }

        batteryOptimizationDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.battery_optimization_title)
                .setMessage(R.string.battery_optimization_message)
                .setPositiveButton(R.string.battery_optimization_open_settings, (dialog, which) -> {
                    requestIgnoreBatteryOptimizations();
                    validateAndStartMonitoring();
                })
                .setNegativeButton(R.string.battery_optimization_skip, (dialog, which) -> validateAndStartMonitoring())
                .show();
    }

    private void requestIgnoreBatteryOptimizations() {
        Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
        intent.setData(Uri.parse("package:" + getPackageName()));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException exception) {
            Toast.makeText(this, R.string.battery_optimization_settings_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void validateAndStartMonitoring() {
        startButton.setEnabled(false);
        startButton.setAlpha(DISABLED_BUTTON_ALPHA);
        showIdleIfEmpty(getString(R.string.monitor_loading));
        executorService.execute(() -> {
            try {
                SelectedArrival selectedArrival = fetchSelectedVehicleArrival();
                int etaMinutes = selectedArrival.arrival.predictTime(selectedArrival.selectedVehicle);
                if (etaMinutes >= 0) {
                    runOnUiThread(this::startMonitoring);
                } else {
                    runOnUiThread(() -> failToStart(getString(R.string.monitor_start_failed_no_info)));
                }
            } catch (IOException exception) {
                Log.e(TAG, "모니터링 시작 전 도착 정보 조회 실패", exception);
                runOnUiThread(() -> failToStart(
                        getString(R.string.monitor_fetch_failed)));
            }
        });
    }

    private void failToStart(String message) {
        startButton.setEnabled(true);
        startButton.setAlpha(1f);
        showIdleIfEmpty(message);
        if (isFinishing() || isDestroyed()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.monitor_start_failed_title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void startMonitoring() {
        BusMonitorService.resetNotificationState(this);
        if (!BusMonitorService.start(this)) {
            failToStart(getString(R.string.monitor_start_failed_background));
            return;
        }
        showIdleIfEmpty(getString(R.string.monitor_loading));
        updateMonitoringUi();
    }

    private void stopMonitoring() {
        BusMonitorService.stop(this);
        updateMonitoringUi();
        refreshArrivalPreview(false);
    }

    private void refreshArrivalPreview() {
        refreshArrivalPreview(true);
    }

    private void refreshArrivalPreview(boolean showLoading) {
        if (previewFetchInFlight || BusMonitorService.isMonitoringActive(this)) {
            return;
        }
        previewFetchInFlight = true;
        retryHandler.removeCallbacksAndMessages(null);
        if (showLoading) {
            showIdleIfEmpty(getString(R.string.monitor_loading));
        }
        executorService.execute(() -> {
            try {
                SelectedArrival selectedArrival = fetchSelectedVehicleArrival();
                int etaMinutes = selectedArrival.arrival.predictTime(selectedArrival.selectedVehicle);
                int locationNo = selectedArrival.arrival.locationNo(selectedArrival.selectedVehicle);
                int seatCount = selectedArrival.arrival.remainSeatCount(selectedArrival.selectedVehicle);
                String stationName = selectedArrival.arrival.stationName(selectedArrival.selectedVehicle);
                runOnUiThread(() -> {
                    previewFetchInFlight = false;
                    if (!isStarted || BusMonitorService.isMonitoringActive(this)) {
                        return;
                    }
                    lastFetchSuccessAtMillis = System.currentTimeMillis();
                    updateLastUpdatedText();
                    renderEta(etaMinutes, locationNo, seatCount, stationName,
                            getString(R.string.monitor_idle));
                    retryHandler.postDelayed(() -> refreshArrivalPreview(false), PREVIEW_REFRESH_INTERVAL_MS);
                });
            } catch (IOException exception) {
                Log.e(TAG, "도착 정보 미리보기 조회 실패", exception);
                runOnUiThread(() -> {
                    previewFetchInFlight = false;
                    if (!isStarted || BusMonitorService.isMonitoringActive(this)) {
                        return;
                    }
                    showIdleIfEmpty(getString(R.string.monitor_fetch_failed));
                    retryHandler.postDelayed(this::refreshArrivalPreview, PREVIEW_RETRY_DELAY_MS);
                });
            }
        });
    }

    private SelectedArrival fetchSelectedVehicleArrival() throws IOException {
        GbisArrivalClient.Arrival arrival = arrivalClient.fetchArrival(
                BusMonitorService.STATION_ID,
                BusMonitorService.ROUTE_ID);
        int selectedVehicle = BusMonitorService.getSelectedVehicle(this);
        return new SelectedArrival(arrival, selectedVehicle);
    }

    private static final class SelectedArrival {
        final GbisArrivalClient.Arrival arrival;
        final int selectedVehicle;

        SelectedArrival(GbisArrivalClient.Arrival arrival, int selectedVehicle) {
            this.arrival = arrival;
            this.selectedVehicle = selectedVehicle;
        }
    }

    private void renderEta(int etaMinutes, int locationNo, int seatCount, String stationName, String fallbackMessage) {
        if (etaMinutes < 0) {
            showIdle(fallbackMessage);
            return;
        }

        idleText.setVisibility(View.GONE);
        heroContent.setVisibility(View.VISIBLE);
        if (lastDisplayedEta == null || lastDisplayedEta != etaMinutes) {
            animateHeroNumberChange(String.valueOf(etaMinutes));
            lastDisplayedEta = etaMinutes;
            heroNumberRow.setContentDescription(getString(R.string.monitor_eta_description, etaMinutes));
        }

        int colorRes = EtaPresenter.isUrgent(etaMinutes) ? R.color.warn : R.color.accent;
        int color = ContextCompat.getColor(this, colorRes);
        heroNumberText.setTextColor(color);
        heroUnitText.setTextColor(color);

        Calendar arrivalTime = Calendar.getInstance();
        if (lastFetchSuccessAtMillis != null) {
            arrivalTime.setTimeInMillis(lastFetchSuccessAtMillis);
        }
        arrivalTime.add(Calendar.MINUTE, etaMinutes);
        arrivalTimeText.setText(getString(R.string.monitor_arrival_time,
                ArrivalRecordStore.formatTime(ArrivalRecordSchedule.secondsOfDay(arrivalTime))));

        locationValueText.setText(locationNo >= 0
                ? getString(R.string.monitor_location_value, locationNo)
                : getString(R.string.monitor_value_unknown));
        seatValueText.setText(seatCount >= 0
                ? getString(R.string.monitor_seat_value, seatCount)
                : getString(R.string.monitor_value_unknown));

        String stationLine = buildStationLine(stationName);
        stationRow.setVisibility(stationLine.isEmpty() ? View.GONE : View.VISIBLE);
        stationNameText.setText(stationLine);

        int nextThreshold = EtaPresenter.nextThreshold(etaMinutes, BusMonitorService.THRESHOLDS);
        nextAlarmText.setText(nextThreshold > 0
                ? getString(R.string.monitor_next_alarm, nextThreshold)
                : getString(R.string.monitor_next_alarm_arrival));
    }

    private void showIdleIfEmpty(String message) {
        if (lastDisplayedEta == null) {
            showIdle(message);
        }
    }

    private void showIdle(String message) {
        heroNumberText.animate().cancel();
        heroContent.setVisibility(View.GONE);
        idleText.setVisibility(View.VISIBLE);
        idleText.setText(message);
        lastDisplayedEta = null;
        heroNumberText.setAlpha(1f);
    }

    private void animateHeroNumberChange(String text) {
        heroNumberText.animate().cancel();
        heroNumberText.animate()
                .alpha(0f)
                .setDuration(HERO_NUMBER_FADE_MS)
                .withEndAction(() -> {
                    heroNumberText.setText(text);
                    heroNumberText.animate().alpha(1f).setDuration(HERO_NUMBER_FADE_MS).start();
                })
                .start();
    }

    private String buildStationLine(String stationName) {
        return EtaPresenter.buildStationLine(stationName, getString(R.string.monitor_station_line));
    }

    private void updateLastUpdatedText() {
        if (lastFetchSuccessAtMillis == null) {
            lastUpdatedText.setText(R.string.monitor_last_updated_loading);
            return;
        }
        long elapsedMinutes = TimeUnit.MILLISECONDS.toMinutes(
                System.currentTimeMillis() - lastFetchSuccessAtMillis);
        boolean stale = elapsedMinutes >= 1;
        lastUpdatedText.setTextColor(ContextCompat.getColor(this, stale ? R.color.warn : R.color.text_muted));
        heroNumberRow.setAlpha(stale ? STALE_NUMBER_ALPHA : 1f);
        lastUpdatedText.setText(elapsedMinutes < 1
                ? getString(R.string.monitor_last_updated_just_now)
                : getString(R.string.monitor_last_updated_minutes_ago, elapsedMinutes));
    }

    private void updateMonitoringUi() {
        boolean monitoring = BusMonitorService.isMonitoringActive(this);
        startButton.setEnabled(true);
        startButton.setAlpha(1f);
        startButton.setVisibility(monitoring ? View.GONE : View.VISIBLE);
        stopButton.setVisibility(monitoring ? View.VISIBLE : View.GONE);
        monitoringBadge.setVisibility(monitoring ? View.VISIBLE : View.GONE);
        if (monitoring) {
            startPulseAnimation();
        } else {
            stopPulseAnimation();
        }

        String alarmTitle = ArrivalAlarm.pendingTitle();
        boolean alarmPending = alarmTitle != null;
        nextAlarmText.setVisibility(monitoring ? View.VISIBLE : View.GONE);
        controlsPanel.setVisibility(alarmPending ? View.INVISIBLE : View.VISIBLE);
        if (alarmPending) {
            alarmTitleText.setText(alarmTitle);
            alarmStopButton.setVisibility(monitoring ? View.VISIBLE : View.GONE);
            if (alarmPanel.getVisibility() != View.VISIBLE) {
                alarmPanel.setAlpha(0f);
                alarmPanel.setVisibility(View.VISIBLE);
                alarmPanel.animate().alpha(1f).setDuration(ALARM_PANEL_FADE_MS).start();
            }
        } else {
            alarmPanel.animate().cancel();
            alarmPanel.setVisibility(View.GONE);
        }

        if (monitoring || alarmPending) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void startPulseAnimation() {
        if (pulseAnimator != null) {
            return;
        }
        pulseAnimator = ObjectAnimator.ofFloat(pulseDot, View.ALPHA, 1f, PULSE_MIN_ALPHA);
        pulseAnimator.setDuration(PULSE_CYCLE_MS);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.start();
    }

    private void stopPulseAnimation() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        pulseDot.setAlpha(1f);
    }
}
