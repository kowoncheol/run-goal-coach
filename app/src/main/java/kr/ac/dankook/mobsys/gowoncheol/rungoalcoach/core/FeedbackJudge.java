package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 주간 피드백 판정 (docs/training-rules.md 10장). */
public final class FeedbackJudge {

    private FeedbackJudge() {
    }

    /**
     * @param plan     판정할 주의 계획
     * @param results  입력된 결과. 결과가 없는 훈련은 미입력으로 본다.
     * @param previous 지난주 피드백. 첫 주면 null. 페이스 미세 조정에 쓴다.
     */
    public static WeeklyFeedback judge(WeeklyPlan plan, List<WorkoutResult> results,
                                       WeeklyFeedback previous) {
        return judgeWithPreviousSignal(plan, results, previous != null ? previous.signal() : null);
    }

    /**
     * 지난주 피드백 대신 지난주 난이도 신호만 받는다. DB에는 신호만 저장하면 된다.
     *
     * @param previousSignal 지난주 피드백의 signal(). 첫 주면 null.
     */
    public static WeeklyFeedback judgeWithPreviousSignal(WeeklyPlan plan, List<WorkoutResult> results,
                                                         DifficultySignal previousSignal) {
        Map<LocalDate, WorkoutResult> byDate = new HashMap<>();
        for (WorkoutResult r : results) {
            byDate.put(r.date(), r);
        }

        int planned = 0;
        int completed = 0;
        int missed = 0;
        int missedCounted = 0;
        int unrecorded = 0;
        int veryHard = 0;
        int hard = 0;
        int easy = 0;
        int burdenMisses = 0;
        int difficultyMissing = 0;
        boolean pain = false;
        double actualKm = 0;
        List<WorkoutResult> notable = new ArrayList<>();

        for (PlannedWorkout w : plan.workouts()) {
            if (w.type() == WorkoutType.REST || w.type() == WorkoutType.RACE) {
                continue;
            }
            planned++;
            WorkoutResult r = byDate.get(w.date());
            if (r == null) {
                unrecorded++;
                continue;
            }
            if (r.isCompleted()) {
                completed++;
                actualKm += r.distanceKm();
                Difficulty d = r.difficulty();
                if (d == null) {
                    difficultyMissing++;
                } else if (d == Difficulty.VERY_HARD) {
                    veryHard++;
                    hard++;
                } else if (d == Difficulty.HARD) {
                    hard++;
                } else if (d == Difficulty.EASY || d == Difficulty.VERY_EASY) {
                    easy++;
                }
                if (d == Difficulty.HARD || d == Difficulty.VERY_HARD) {
                    notable.add(r);
                }
            } else {
                missed++;
                notable.add(r);
                MissReason reason = r.missReason();
                if (reason != MissReason.EXTERNAL) {
                    missedCounted++;
                }
                if (reason == MissReason.BURDEN) {
                    burdenMisses++;
                } else if (reason == MissReason.PAIN) {
                    pain = true;
                }
            }
        }

        int denominator = completed + missedCounted;
        double rate = denominator == 0 ? Double.NaN : (double) completed / denominator;
        Set<FeedbackNote> notes = EnumSet.noneOf(FeedbackNote.class);
        boolean taper = plan.phase() == Phase.TAPER || plan.phase() == Phase.RACE_WEEK;

        Adjustment adjustment;
        Basis basis;
        int strain = veryHard + burdenMisses;
        boolean highCompletion = !Double.isNaN(rate) && rate >= Rules.COMPLETION_THRESHOLD;
        if (pain) {
            // 안전 안내가 가장 중요하므로 기록 부족이나 테이퍼여도 먼저 확인한다.
            notes.add(FeedbackNote.PAIN_ADVICE);
            adjustment = taper ? Adjustment.MAINTAIN : Adjustment.RECOVER;
            basis = taper ? Basis.TAPER : Basis.PAIN;
        } else if (taper) {
            adjustment = Adjustment.MAINTAIN;
            basis = Basis.TAPER;
        } else if (unrecorded * 2 >= planned || denominator == 0) {
            adjustment = Adjustment.MAINTAIN;
            basis = Basis.INSUFFICIENT_RECORDS;
        } else if (strain >= Rules.STRAIN_DECREASE_COUNT) {
            adjustment = Adjustment.DECREASE;
            basis = Basis.STRAIN;
        } else if (strain == 1 || (highCompletion && hard > 0)) {
            adjustment = Adjustment.MAINTAIN;
            basis = Basis.HARD_SIGNAL;
        } else if (highCompletion) {
            if (difficultyMissing > 0) {
                adjustment = Adjustment.MAINTAIN;
                basis = Basis.DIFFICULTY_MISSING;
                notes.add(FeedbackNote.RECORD_DIFFICULTY);
            } else if (plan.isPartialWeek()) {
                adjustment = Adjustment.MAINTAIN;
                basis = Basis.PARTIAL_WEEK;
            } else {
                adjustment = Adjustment.INCREASE;
                basis = Basis.ALL_COMFORTABLE;
            }
        } else {
            adjustment = Adjustment.MAINTAIN;
            basis = Basis.LOW_COMPLETION;
            notes.add(FeedbackNote.CHECK_AVAILABLE_DAYS);
        }

        double plannedKm = plan.totalKm();
        if (plannedKm > 0 && actualKm >= plannedKm * Rules.OVERRUN_RATIO) {
            notes.add(FeedbackNote.RAN_MORE_THAN_PLANNED);
        }

        int rated = completed - difficultyMissing;
        DifficultySignal signal = DifficultySignal.NEUTRAL;
        if (rated > 0 && easy == rated) {
            signal = DifficultySignal.ALL_EASY;
        } else if (rated > 0 && hard * 2 > rated) {
            signal = DifficultySignal.MOSTLY_HARD;
        }
        double paceChange = 0;
        if (previousSignal == signal) {
            if (signal == DifficultySignal.ALL_EASY) {
                paceChange = -Rules.PACE_ADJUST_SEC;
                notes.add(FeedbackNote.PACE_FASTER_TRY_TIME_TRIAL);
            } else if (signal == DifficultySignal.MOSTLY_HARD) {
                paceChange = Rules.PACE_ADJUST_SEC;
                notes.add(FeedbackNote.PACE_SLOWER);
            }
        }

        return new WeeklyFeedback(planned, completed, missed, unrecorded, rate, plannedKm, actualKm,
                adjustment, basis, notes, signal, paceChange, notable, byDate);
    }
}
