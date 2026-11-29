package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.content.Context;

import java.time.DayOfWeek;
import java.time.LocalDate;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.R;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Basis;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Difficulty;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.FeedbackNote;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalGrade;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.GoalIssue;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.MissReason;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.Phase;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.ResultIssue;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;

/** core 값을 strings.xml 문장으로 바꾼다. */
public final class Labels {

    private Labels() {
    }

    public static String day(Context c, DayOfWeek d) {
        switch (d) {
            case MONDAY:
                return c.getString(R.string.day_mon);
            case TUESDAY:
                return c.getString(R.string.day_tue);
            case WEDNESDAY:
                return c.getString(R.string.day_wed);
            case THURSDAY:
                return c.getString(R.string.day_thu);
            case FRIDAY:
                return c.getString(R.string.day_fri);
            case SATURDAY:
                return c.getString(R.string.day_sat);
            default:
                return c.getString(R.string.day_sun);
        }
    }

    public static String date(Context c, LocalDate d) {
        return c.getString(R.string.date_format, d.getYear(), d.getMonthValue(), d.getDayOfMonth());
    }

    public static String weekRange(Context c, LocalDate weekStart) {
        LocalDate end = weekStart.plusDays(6);
        return c.getString(R.string.week_range, weekStart.getYear(), weekStart.getMonthValue(),
                weekStart.getDayOfMonth(), end.getMonthValue(), end.getDayOfMonth());
    }

    public static String phase(Context c, Phase p) {
        switch (p) {
            case BASE:
                return c.getString(R.string.phase_base);
            case BUILD:
                return c.getString(R.string.phase_build);
            case TAPER:
                return c.getString(R.string.phase_taper);
            default:
                return c.getString(R.string.phase_race_week);
        }
    }

    public static String type(Context c, WorkoutType t) {
        switch (t) {
            case EASY:
                return c.getString(R.string.type_easy);
            case LONG:
                return c.getString(R.string.type_long);
            case TEMPO:
                return c.getString(R.string.type_tempo);
            case INTERVAL:
                return c.getString(R.string.type_interval);
            case RACE:
                return c.getString(R.string.type_race);
            default:
                return c.getString(R.string.type_rest);
        }
    }

    /** 처방 내용 한 줄. 휴식이면 빈 문자열. */
    public static String detail(Context c, PlannedWorkout w) {
        String fast = TimeText.formatPace(w.paceFastSecPerKm());
        String slow = TimeText.formatPace(w.paceSlowSecPerKm());
        switch (w.type()) {
            case EASY:
                return c.getString(R.string.detail_easy, w.durationMin(), w.distanceKm(), fast, slow);
            case LONG:
                return c.getString(R.string.detail_long, w.distanceKm(), fast, slow);
            case TEMPO:
                if (w.cruiseRepKm() > 0) {
                    int reps = (int) Math.round(w.tempoKm() / w.cruiseRepKm());
                    return c.getString(R.string.detail_tempo_cruise, w.warmupMin(),
                            w.cruiseRepKm(), reps, fast)
                            + "\n" + c.getString(R.string.detail_total, w.distanceKm());
                }
                return c.getString(R.string.detail_tempo, w.warmupMin(), w.tempoKm(), fast)
                        + "\n" + c.getString(R.string.detail_total, w.distanceKm());
            case INTERVAL:
                String repTime = TimeText.formatDuration(
                        w.paceFastSecPerKm() * w.intervalRepMeters() / 1000.0);
                return c.getString(R.string.detail_interval, w.warmupMin(), w.intervalRepMeters(),
                        w.intervalReps(), fast, repTime, w.recoveryMeters(),
                        TimeText.formatDuration(w.recoverySec()))
                        + "\n" + c.getString(R.string.detail_total, w.distanceKm());
            case RACE:
                return c.getString(R.string.detail_race, w.distanceKm());
            default:
                return "";
        }
    }

    public static String difficulty(Context c, Difficulty d) {
        switch (d) {
            case VERY_EASY:
                return c.getString(R.string.difficulty_very_easy);
            case EASY:
                return c.getString(R.string.difficulty_easy);
            case MODERATE:
                return c.getString(R.string.difficulty_moderate);
            case HARD:
                return c.getString(R.string.difficulty_hard);
            default:
                return c.getString(R.string.difficulty_very_hard);
        }
    }

    public static String reason(Context c, MissReason r) {
        switch (r) {
            case SCHEDULE:
                return c.getString(R.string.reason_schedule);
            case BURDEN:
                return c.getString(R.string.reason_burden);
            case PAIN:
                return c.getString(R.string.reason_pain);
            default:
                return c.getString(R.string.reason_external);
        }
    }

    /** 계획 화면의 결과 상태 한 줄. */
    public static String status(Context c, WorkoutResult r) {
        if (r == null) {
            return c.getString(R.string.status_unrecorded);
        }
        if (r.isCompleted()) {
            return r.difficulty() != null
                    ? c.getString(R.string.status_done, difficulty(c, r.difficulty()))
                    : c.getString(R.string.status_done_no_difficulty);
        }
        return c.getString(R.string.status_missed, reason(c, r.missReason()));
    }

    public static String basis(Context c, Basis b) {
        switch (b) {
            case PAIN:
                return c.getString(R.string.basis_pain);
            case STRAIN:
                return c.getString(R.string.basis_strain);
            case HARD_SIGNAL:
                return c.getString(R.string.basis_hard_signal);
            case ALL_COMFORTABLE:
                return c.getString(R.string.basis_all_comfortable);
            case LOW_COMPLETION:
                return c.getString(R.string.basis_low_completion);
            case INSUFFICIENT_RECORDS:
                return c.getString(R.string.basis_insufficient_records);
            case DIFFICULTY_MISSING:
                return c.getString(R.string.basis_difficulty_missing);
            case TAPER:
                return c.getString(R.string.basis_taper);
            default:
                return c.getString(R.string.basis_partial_week);
        }
    }

    public static String note(Context c, FeedbackNote n) {
        switch (n) {
            case CHECK_AVAILABLE_DAYS:
                return c.getString(R.string.note_check_days);
            case PAIN_ADVICE:
                return c.getString(R.string.note_pain);
            case RAN_MORE_THAN_PLANNED:
                return c.getString(R.string.note_ran_more);
            case RECORD_DIFFICULTY:
                return c.getString(R.string.note_record_difficulty);
            case PACE_FASTER_TRY_TIME_TRIAL:
                return c.getString(R.string.note_pace_faster);
            default:
                return c.getString(R.string.note_pace_slower);
        }
    }

    public static String grade(Context c, GoalGrade g) {
        switch (g) {
            case REALISTIC:
                return c.getString(R.string.grade_realistic);
            case CHALLENGING:
                return c.getString(R.string.grade_challenging);
            default:
                return c.getString(R.string.grade_too_aggressive);
        }
    }

    public static String goalIssue(Context c, GoalIssue i) {
        switch (i) {
            case RACE_TOO_SOON:
                return c.getString(R.string.issue_race_too_soon);
            case RACE_TOO_FAR:
                return c.getString(R.string.issue_race_too_far);
            case GOAL_OUT_OF_RANGE:
                return c.getString(R.string.issue_goal_out_of_range);
            case GOAL_NOT_FASTER:
                return c.getString(R.string.issue_goal_not_faster);
            case PB_OUT_OF_RANGE:
                return c.getString(R.string.issue_pb_out_of_range);
            case PB_DATE_IN_FUTURE:
                return c.getString(R.string.issue_pb_date_in_future);
            case WEEKLY_OUT_OF_RANGE:
                return c.getString(R.string.issue_weekly_out_of_range);
            case LONGEST_OUT_OF_RANGE:
                return c.getString(R.string.issue_longest_out_of_range);
            case LONGEST_OVER_WEEKLY:
                return c.getString(R.string.issue_longest_over_weekly);
            case TOO_FEW_DAYS:
                return c.getString(R.string.issue_too_few_days);
            case WARN_PB_OLD:
                return c.getString(R.string.warn_pb_old);
            case WARN_HALF_TWO_DAYS:
                return c.getString(R.string.warn_half_two_days);
            default:
                return c.getString(R.string.warn_half_low_mileage);
        }
    }

    public static String resultIssue(Context c, ResultIssue i) {
        switch (i) {
            case DISTANCE_OUT_OF_RANGE:
                return c.getString(R.string.issue_distance);
            case TIME_OUT_OF_RANGE:
                return c.getString(R.string.issue_time);
            default:
                return c.getString(R.string.issue_pace);
        }
    }
}
