package com.example.minseo9;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {
    private static final String[] DAY_OF_WEEK_LABELS = {"일", "월", "화", "수", "목", "금", "토"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.historyRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        findViewById(R.id.backButton).setOnClickListener(view -> finish());
    }

    @Override
    protected void onStart() {
        super.onStart();
        List<ArrivalRecordStore.Record> records = ArrivalRecordStore.load(this);
        boolean empty = records.isEmpty();
        findViewById(R.id.emptyText).setVisibility(empty ? View.VISIBLE : View.GONE);
        findViewById(R.id.historyContent).setVisibility(empty ? View.GONE : View.VISIBLE);

        ArrivalChartView chartView = findViewById(R.id.chartView);
        chartView.setRecords(records, Calendar.getInstance());

        ViewGroup tableRows = findViewById(R.id.tableRows);
        tableRows.removeAllViews();
        for (int i = records.size() - 1; i >= 0; i--) {
            ArrivalRecordStore.Record record = records.get(i);
            View row = getLayoutInflater().inflate(R.layout.item_history_row, tableRows, false);
            ((TextView) row.findViewById(R.id.rowDateText)).setText(formatDate(record.date));
            TextView timeText = row.findViewById(R.id.rowTimeText);
            if (record.arrived()) {
                timeText.setText(ArrivalRecordStore.formatTime(record.secondsOfDay));
            } else {
                timeText.setText(R.string.history_no_arrival);
                timeText.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            }
            tableRows.addView(row);
        }
    }

    private String formatDate(String date) {
        String[] parts = date.split("-");
        Calendar day = Calendar.getInstance();
        day.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
        return String.format(Locale.KOREA, "%d월 %d일 (%s)",
                day.get(Calendar.MONTH) + 1,
                day.get(Calendar.DAY_OF_MONTH),
                DAY_OF_WEEK_LABELS[day.get(Calendar.DAY_OF_WEEK) - 1]);
    }
}
