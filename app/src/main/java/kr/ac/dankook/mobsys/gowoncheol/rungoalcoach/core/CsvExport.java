package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 훈련 기록을 CSV 문자열로 만든다. 파일 저장은 앱 쪽에서 한다. */
public final class CsvExport {

    public static final String HEADER =
            "date,type,planned_km,status,actual_km,actual_time,difficulty,miss_reason";

    private CsvExport() {
    }

    public static String build(List<WeeklyPlan> plans, Map<LocalDate, WorkoutResult> results) {
        StringBuilder sb = new StringBuilder(HEADER);
        for (WeeklyPlan plan : plans) {
            for (PlannedWorkout w : plan.workouts()) {
                if (w.type() == WorkoutType.REST || w.type() == WorkoutType.RACE) {
                    continue;
                }
                WorkoutResult r = results.get(w.date());
                sb.append('\n').append(w.date()).append(',').append(w.type().name())
                        .append(',').append(w.distanceKm()).append(',');
                if (r == null) {
                    sb.append("UNRECORDED,,,,");
                } else if (r.isCompleted()) {
                    sb.append("COMPLETED,")
                            .append(String.format(Locale.ROOT, "%.1f", r.distanceKm())).append(',')
                            .append(TimeText.formatDuration(r.durationSec())).append(',')
                            .append(r.difficulty() != null ? r.difficulty().name() : "").append(',');
                } else {
                    sb.append("MISSED,,,,").append(r.missReason().name());
                }
            }
        }
        return sb.toString();
    }
}
