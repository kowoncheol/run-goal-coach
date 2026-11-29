package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.CoachRepository;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui.Screens;

/** 시작 화면. 목표가 있으면 이번 주 계획으로, 없으면 목표 설정으로 보낸다. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CoachRepository repo = new CoachRepository(this);
        Screens.IO.execute(() -> {
            boolean hasGoal = repo.goal() != null;
            runOnUiThread(() -> {
                Class<?> next = hasGoal ? PlanActivity.class : GoalActivity.class;
                startActivity(new Intent(this, next));
                finish();
            });
        });
    }
}
