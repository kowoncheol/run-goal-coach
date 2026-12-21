package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Basis;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.CsvExport;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Difficulty;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.DifficultySignal;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.FeedbackJudge;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.FeedbackNote;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.MissReason;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Phase;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlanRequest;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.RaceDistance;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TrainingHistory;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Vdot;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyFeedback;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlan;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WeeklyPlanner;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;

/**
 * DB와 core 로직을 잇는다. 모든 메서드는 DB를 쓰므로 메인 스레드가 아닌 곳에서 부른다.
 */
public final class CoachRepository {

    private final Context appContext;
    private final AppDatabase db;
    private final CoachDao dao;

    public CoachRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.db = AppDatabase.get(context);
        this.dao = db.dao();
    }

    public static LocalDate monday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    // ---- 목표 ----

    /** 저장된 목표. 없으면 null. */
    public GoalEntity goal() {
        return dao.goal();
    }

    /**
     * 목표를 저장한다. 이번 주부터의 계획과 피드백은 지우고 새 목표로 다시 만든다.
     * 지난 계획과 훈련 결과는 그대로 둔다.
     */
    public void saveGoal(GoalEntity goal, LocalDate today) {
        db.runInTransaction(() -> {
            goal.id = 1;
            goal.programStartEpochDay = programStartFor(goal, today);
            dao.saveGoal(goal);
            long thisWeek = monday(today).toEpochDay();
            dao.deleteWorkoutsFrom(thisWeek);
            dao.deletePlansFrom(thisWeek);
            dao.deleteFeedbackFrom(thisWeek);
        });
    }

    /** 같은 대회를 이어서 준비하면 원래 시작일을, 새 대회면 오늘을 시작일로 쓴다. */
    public long programStartFor(GoalEntity goal, LocalDate today) {
        GoalEntity old = dao.goal();
        boolean sameRace = old != null
                && old.raceDistance.equals(goal.raceDistance)
                && old.raceDateEpochDay == goal.raceDateEpochDay;
        return sameRace ? old.programStartEpochDay : today.toEpochDay();
    }

    /** 목표, 계획, 훈련 기록, 피드백을 모두 지운다. 되돌릴 수 없다. */
    public void resetAll() {
        db.runInTransaction(() -> {
            dao.deleteAllFeedback();
            dao.deleteAllResults();
            dao.deleteAllWorkouts();
            dao.deleteAllPlans();
            dao.deleteGoal();
        });
    }

    public static Set<DayOfWeek> daysFromMask(int mask) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (DayOfWeek d : DayOfWeek.values()) {
            if ((mask & (1 << (d.getValue() - 1))) != 0) {
                days.add(d);
            }
        }
        return days;
    }

    public static int maskFromDays(Set<DayOfWeek> days) {
        int mask = 0;
        for (DayOfWeek d : days) {
            mask |= 1 << (d.getValue() - 1);
        }
        return mask;
    }

    // ---- 계획 ----

    /**
     * 그 주의 계획. 저장된 계획이 없으면 만든다.
     * 목표가 없거나 대회가 끝난 주면 null.
     */
    public WeeklyPlan planForWeek(LocalDate weekStart, LocalDate today) {
        WeeklyPlan stored = storedPlan(weekStart);
        if (stored != null) {
            return stored;
        }
        GoalEntity goal = dao.goal();
        if (goal == null) {
            return null;
        }
        LocalDate raceDate = LocalDate.ofEpochDay(goal.raceDateEpochDay);
        if (weekStart.isAfter(monday(raceDate))) {
            return null;
        }
        LocalDate programStart = LocalDate.ofEpochDay(goal.programStartEpochDay);
        LocalDate planDate = weekStart.isBefore(today) ? today : weekStart;
        if (planDate.isBefore(programStart)) {
            planDate = programStart;
        }
        if (planDate.isAfter(weekStart.plusDays(6))) {
            // 이미 지난 주인데 계획이 없으면 새로 만들지 않는다.
            return null;
        }
        return buildPlan(goal, weekStart, planDate);
    }

    /** planDate부터의 계획을 만들어 저장한다. */
    private WeeklyPlan buildPlan(GoalEntity goal, LocalDate weekStart, LocalDate planDate) {
        TrainingHistory history = historyBefore(weekStart);
        PlanRequest request = requestBuilder(goal, planDate)
                .longestRecentKm(longestRecentKm(goal, planDate))
                .history(history)
                .build();
        WeeklyPlan plan = WeeklyPlanner.plan(request);
        savePlan(plan, history);
        return plan;
    }

    /** 목표 값으로 계획 요청의 공통 부분을 채운다. 최근 최장 거리와 지난 기록은 호출하는 쪽에서 넣는다. */
    public static PlanRequest.Builder requestBuilder(GoalEntity goal, LocalDate planDate) {
        return PlanRequest.builder()
                .raceDistance(RaceDistance.valueOf(goal.raceDistance))
                .raceDate(LocalDate.ofEpochDay(goal.raceDateEpochDay))
                .programStart(LocalDate.ofEpochDay(goal.programStartEpochDay))
                .planDate(planDate)
                .availableDays(daysFromMask(goal.availableDaysMask))
                .vdot(Vdot.fromRace(goal.pbMeters, goal.pbSeconds))
                .usualWeeklyKm(goal.usualWeeklyKm)
                .longestRecentKm(goal.longestRecentKm);
    }

    /** 훈련 시작 주를 1주차로 센 주 번호. */
    public static int weekNumber(GoalEntity goal, LocalDate weekStart) {
        LocalDate first = monday(LocalDate.ofEpochDay(goal.programStartEpochDay));
        return (int) ChronoUnit.WEEKS.between(first, weekStart) + 1;
    }

    /** 대회까지 남은 날 수. */
    public static long daysToRace(GoalEntity goal, LocalDate today) {
        return ChronoUnit.DAYS.between(today, LocalDate.ofEpochDay(goal.raceDateEpochDay));
    }

    /** 이 주보다 앞선 가장 최근 계획의 피드백에서 다음 주 요약을 꺼낸다. 판정 전이면 지금 판정한다. */
    private TrainingHistory historyBefore(LocalDate weekStart) {
        PlanEntity previous = dao.planBefore(weekStart.toEpochDay());
        if (previous == null) {
            return null;
        }
        FeedbackEntity feedback = dao.feedback(previous.weekStartEpochDay);
        if (feedback == null) {
            judgeWeek(LocalDate.ofEpochDay(previous.weekStartEpochDay));
            feedback = dao.feedback(previous.weekStartEpochDay);
        }
        return feedback != null && feedback.nextHistory != null
                ? feedback.nextHistory.toHistory() : null;
    }

    /** 최근 30일 최장 거리: 목표 설정 때 입력한 값(30일 이내일 때)과 완료한 결과 중 큰 값. */
    private double longestRecentKm(GoalEntity goal, LocalDate planDate) {
        long from = planDate.minusDays(30).toEpochDay();
        double longest = 0;
        if (goal.programStartEpochDay >= from) {
            longest = goal.longestRecentKm;
        }
        Double completed = dao.longestCompleted(from, planDate.toEpochDay());
        if (completed != null) {
            longest = Math.max(longest, completed);
        }
        return longest;
    }

    private WeeklyPlan storedPlan(LocalDate weekStart) {
        PlanEntity p = dao.plan(weekStart.toEpochDay());
        if (p == null) {
            return null;
        }
        List<PlannedWorkout> workouts = new ArrayList<>();
        for (WorkoutEntity w : dao.workouts(p.weekStartEpochDay)) {
            workouts.add(PlannedWorkout.restore(LocalDate.ofEpochDay(w.dateEpochDay),
                    WorkoutType.valueOf(w.type), w.distanceKm, w.durationMin,
                    w.paceFastSecPerKm, w.paceSlowSecPerKm, w.warmupMin, w.tempoKm,
                    w.cruiseRepKm, w.intervalStage, w.intervalRepMeters, w.intervalReps,
                    w.recoveryMeters, w.recoverySec));
        }
        return WeeklyPlan.restore(weekStart, Phase.valueOf(p.phase), p.baseVolumeKm,
                workouts, p.partialWeek);
    }

    private void savePlan(WeeklyPlan plan, TrainingHistory inputHistory) {
        db.runInTransaction(() -> {
            PlanEntity p = new PlanEntity();
            p.weekStartEpochDay = plan.weekStart().toEpochDay();
            p.phase = plan.phase().name();
            p.baseVolumeKm = plan.baseVolumeKm();
            p.partialWeek = plan.isPartialWeek();
            p.inputHistory = HistoryColumns.from(inputHistory);
            dao.savePlan(p);

            List<WorkoutEntity> rows = new ArrayList<>();
            for (PlannedWorkout w : plan.workouts()) {
                WorkoutEntity e = new WorkoutEntity();
                e.weekStartEpochDay = p.weekStartEpochDay;
                e.dateEpochDay = w.date().toEpochDay();
                e.type = w.type().name();
                e.distanceKm = w.distanceKm();
                e.durationMin = w.durationMin();
                e.paceFastSecPerKm = w.paceFastSecPerKm();
                e.paceSlowSecPerKm = w.paceSlowSecPerKm();
                e.warmupMin = w.warmupMin();
                e.tempoKm = w.tempoKm();
                e.cruiseRepKm = w.cruiseRepKm();
                e.intervalStage = w.intervalStage();
                e.intervalRepMeters = w.intervalRepMeters();
                e.intervalReps = w.intervalReps();
                e.recoveryMeters = w.recoveryMeters();
                e.recoverySec = w.recoverySec();
                rows.add(e);
            }
            dao.insertWorkouts(rows);
        });
    }

    // ---- 결과 ----

    /** 그날 결과. 미입력이면 null. */
    public WorkoutResult result(LocalDate date) {
        return toResult(dao.result(date.toEpochDay()));
    }

    /** 결과를 저장한다. result가 null이면 그날 기록을 지운다. */
    public void saveResult(LocalDate date, WorkoutResult result, LocalDate today) {
        db.runInTransaction(() -> {
            if (result == null) {
                dao.deleteResult(date.toEpochDay());
            } else {
                ResultEntity e = new ResultEntity();
                e.dateEpochDay = date.toEpochDay();
                e.completed = result.isCompleted();
                e.distanceKm = result.distanceKm();
                e.durationSec = result.durationSec();
                e.difficulty = result.difficulty() != null ? result.difficulty().name() : null;
                e.missReason = result.missReason() != null ? result.missReason().name() : null;
                dao.saveResult(e);
            }
            // 이 주의 판정과 미리 만든 다음 주 이후 계획은 바뀐 기록으로 다시 만든다.
            // 이미 시작한 이번 주 계획은 남겨 둔다.
            long weekStart = monday(date).toEpochDay();
            long thisWeek = monday(today).toEpochDay();
            long firstReplan = Math.max(weekStart, thisWeek) + 7;
            PlanEntity current = dao.plan(thisWeek);
            boolean fullWeek = current != null && !current.partialWeek;
            boolean replanThisWeek = weekStart < thisWeek && current != null
                    && dao.results(thisWeek, thisWeek + 6).isEmpty();
            if (replanThisWeek) {
                // 월요일에 앱을 먼저 열고 나서 지난 일요일 기록을 넣는 경우:
                // 이번 주 기록이 아직 없으면 이번 주 계획도 바뀐 기록으로 다시 만든다.
                firstReplan = thisWeek;
            }
            dao.deleteFeedbackFrom(weekStart);
            dao.deleteWorkoutsFrom(firstReplan);
            dao.deletePlansFrom(firstReplan);
            if (replanThisWeek) {
                // 원래 온전한 한 주였으면 월요일부터, 아니면 오늘부터 다시 만든다.
                GoalEntity goal = dao.goal();
                LocalDate start = LocalDate.ofEpochDay(Math.max(thisWeek, goal.programStartEpochDay));
                LocalDate planDate = fullWeek ? LocalDate.ofEpochDay(thisWeek)
                        : (today.isAfter(start) ? today : start);
                buildPlan(goal, LocalDate.ofEpochDay(thisWeek), planDate);
            }
        });
    }

    private List<WorkoutResult> resultsOfWeek(LocalDate weekStart) {
        List<WorkoutResult> list = new ArrayList<>();
        for (ResultEntity e : dao.results(weekStart.toEpochDay(), weekStart.plusDays(6).toEpochDay())) {
            list.add(toResult(e));
        }
        return list;
    }

    private static WorkoutResult toResult(ResultEntity e) {
        if (e == null) {
            return null;
        }
        LocalDate date = LocalDate.ofEpochDay(e.dateEpochDay);
        if (e.completed) {
            return WorkoutResult.completed(date, e.distanceKm, e.durationSec,
                    e.difficulty != null ? Difficulty.valueOf(e.difficulty) : null);
        }
        return WorkoutResult.missed(date,
                e.missReason != null ? MissReason.valueOf(e.missReason) : MissReason.EXTERNAL);
    }

    // ---- 피드백 ----

    /** 그 주를 지금까지의 기록으로 판정하고 저장한다. 계획이 없으면 null. */
    public WeeklyFeedback judgeWeek(LocalDate weekStart) {
        PlanEntity p = dao.plan(weekStart.toEpochDay());
        WeeklyPlan plan = storedPlan(weekStart);
        if (p == null || plan == null) {
            return null;
        }
        FeedbackEntity previous = dao.feedback(weekStart.minusWeeks(1).toEpochDay());
        DifficultySignal previousSignal = previous != null && previous.signal != null
                ? DifficultySignal.valueOf(previous.signal) : null;

        WeeklyFeedback feedback = FeedbackJudge.judgeWithPreviousSignal(
                plan, resultsOfWeek(weekStart), previousSignal);
        TrainingHistory inputHistory = p.inputHistory != null ? p.inputHistory.toHistory() : null;
        TrainingHistory next = TrainingHistory.next(plan, feedback, inputHistory);

        FeedbackEntity e = new FeedbackEntity();
        e.weekStartEpochDay = weekStart.toEpochDay();
        e.adjustment = feedback.adjustment().name();
        e.basis = feedback.basis().name();
        StringBuilder notes = new StringBuilder();
        for (FeedbackNote n : feedback.notes()) {
            if (notes.length() > 0) {
                notes.append(',');
            }
            notes.append(n.name());
        }
        e.notes = notes.toString();
        e.signal = feedback.signal().name();
        // 분모가 0이면 NaN인데 SQLite는 NaN을 NULL로 바꿔 NOT NULL 열에 넣지 못한다.
        e.completionRate = Double.isNaN(feedback.completionRate()) ? -1 : feedback.completionRate();
        e.plannedKm = feedback.plannedKm();
        e.actualKm = feedback.actualKm();
        e.nextHistory = HistoryColumns.from(next);
        dao.saveFeedback(e);
        return feedback;
    }

    // ---- 지난 훈련 기록 ----

    /**
     * 이번 주보다 앞선 주들의 요약을 최근 주부터 돌려준다.
     * 끝난 주인데 아직 판정하지 않았으면 지금 판정해서 저장한다.
     */
    public List<WeekSummary> pastWeeks(LocalDate today) {
        GoalEntity goal = dao.goal();
        long thisWeek = monday(today).toEpochDay();
        List<PlanEntity> plans = dao.allPlans();
        List<WeekSummary> list = new ArrayList<>();
        // 판정은 지난주 판정을 참고하므로 오래된 주부터 판정하고, 목록은 최근 주부터 보여 준다.
        for (PlanEntity p : plans) {
            if (p.weekStartEpochDay >= thisWeek) {
                continue;
            }
            LocalDate weekStart = LocalDate.ofEpochDay(p.weekStartEpochDay);
            WeeklyPlan plan = storedPlan(weekStart);
            if (plan == null) {
                continue;
            }
            int planned = 0;
            int completed = 0;
            double doneKm = 0;
            for (PlannedWorkout w : plan.workouts()) {
                if (w.type() == WorkoutType.REST || w.type() == WorkoutType.RACE) {
                    continue;
                }
                planned++;
                ResultEntity r = dao.result(w.date().toEpochDay());
                if (r != null && r.completed) {
                    completed++;
                    doneKm += r.distanceKm;
                }
            }
            FeedbackEntity f = dao.feedback(p.weekStartEpochDay);
            Basis basis = null;
            if (f != null) {
                basis = Basis.valueOf(f.basis);
            } else {
                WeeklyFeedback judged = judgeWeek(weekStart);
                basis = judged != null ? judged.basis() : null;
            }
            int weekNo = goal != null ? weekNumber(goal, weekStart) : 0;
            list.add(0, new WeekSummary(weekStart, weekNo, plan.phase(), planned, completed,
                    plan.totalKm(), doneKm, basis));
        }
        return list;
    }

    /** 바로 지난주에 계획이 있었으면 그 주 월요일, 없으면 null. 홈의 지난주 결과 버튼에 쓴다. */
    public LocalDate lastFinishedWeek(LocalDate today) {
        LocalDate lastWeek = monday(today).minusWeeks(1);
        return dao.plan(lastWeek.toEpochDay()) != null ? lastWeek : null;
    }

    // ---- 기록 내보내기 (5주차 파일 입출력) ----

    /**
     * 지금까지의 계획과 결과를 CSV 파일로 앱 전용 저장소(Documents)에 쓴다.
     * 외부 저장소를 쓸 수 없으면 내부 저장소에 쓴다. 쓴 파일을 돌려준다.
     */
    public File exportCsv(LocalDate today) throws IOException {
        List<WeeklyPlan> plans = new ArrayList<>();
        for (PlanEntity p : dao.allPlans()) {
            WeeklyPlan plan = storedPlan(LocalDate.ofEpochDay(p.weekStartEpochDay));
            if (plan != null) {
                plans.add(plan);
            }
        }
        Map<LocalDate, WorkoutResult> results = new HashMap<>();
        for (ResultEntity e : dao.allResults()) {
            WorkoutResult r = toResult(e);
            results.put(r.date(), r);
        }
        String csv = CsvExport.build(plans, results);

        File dir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (dir == null) {
            dir = appContext.getFilesDir();
        }
        File file = new File(dir, "run_goal_coach_" + today + ".csv");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(csv.getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }
}
