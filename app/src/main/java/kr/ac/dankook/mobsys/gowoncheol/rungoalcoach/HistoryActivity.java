package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.WeekSummary;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.BackgroundTask;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Labels;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Motion;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.WeekAdapter;

/** 지난 훈련 기록 화면. 주를 누르면 그 주의 요일별 기록을 연다. */
public class HistoryActivity extends AppCompatActivity {

    private CoachRepository repo;
    private WeekAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Screens.enableEdgeToEdge(this);
        setContentView(R.layout.activity_history);
        Screens.applySystemBarPadding(this, R.id.main);
        repo = new CoachRepository(this);

        adapter = new WeekAdapter(week -> startActivity(PlanActivity.intent(this, week)));
        RecyclerView list = findViewById(R.id.weekList);
        list.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnExport).setOnClickListener(v -> exportCsv());
        Motion.pressable(findViewById(R.id.btnBack), findViewById(R.id.btnExport));
    }

    @Override
    protected void onResume() {
        super.onResume();
        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> repo.pastWeeks(today), this::render);
    }

    private void render(List<WeekSummary> weeks) {
        int runs = 0;
        double km = 0;
        for (WeekSummary w : weeks) {
            runs += w.completed;
            km += w.doneKm;
        }
        ((TextView) findViewById(R.id.tvTotalRuns)).setText(getString(R.string.value_runs, runs));
        ((TextView) findViewById(R.id.tvTotalKm)).setText(
                Labels.withUnit(this, Labels.km(km), getString(R.string.unit_km)));
        findViewById(R.id.tvEmpty).setVisibility(weeks.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.submit(weeks);
    }

    /** 훈련 기록을 CSV 파일로 앱 전용 저장소에 쓴다 (5주차 파일 입출력). */
    private void exportCsv() {
        LocalDate today = LocalDate.now();
        BackgroundTask.start(() -> {
            try {
                return repo.exportCsv(today);
            } catch (IOException e) {
                return (File) null;
            }
        }, file -> Toast.makeText(this,
                file != null ? getString(R.string.export_done, file.getAbsolutePath())
                        : getString(R.string.export_fail),
                Toast.LENGTH_LONG).show());
    }
}
