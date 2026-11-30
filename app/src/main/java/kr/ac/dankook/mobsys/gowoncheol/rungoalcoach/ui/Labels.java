package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;

import androidx.core.content.ContextCompat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Locale;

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
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;

/** core 값을 strings.xml 문장과 화면 표기로 바꾼다. */
public final class Labels {

    private Labels() {
    }

    // ---- 숫자 표기 ----

    /** 거리: 소수 첫째 자리까지 (16.8). */
    public static String km(double km) {
        return String.format(Locale.ROOT, "%.1f", km);
    }

    /** 페이스(초/km)를 러너 표기 6'56"로. */
    public static String pace(double secPerKm) {
        long s = Math.round(secPerKm);
        return String.format(Locale.ROOT, "%d'%02d\"", s / 60, s % 60);
    }

    public static String paceRange(Context c, double fast, double slow) {
        return c.getString(R.string.pace_range, pace(fast), pace(slow));
    }

    /** "16.8 KM"처럼 단위만 작고 흐리게. */
    public static CharSequence withUnit(Context c, String value, String unit) {
        SpannableString s = new SpannableString(value + " " + unit);
        int start = value.length() + 1;
        s.setSpan(new RelativeSizeSpan(0.6f), start, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new ForegroundColorSpan(ContextCompat.getColor(c, R.color.text_2)),
                start, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return s;
    }

    // ---- 날짜 ----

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

    /** MON, TUE ... */
    public static String dayShort(DayOfWeek d) {
        return d.name().substring(0, 3);
    }

    public static String dateDot(Context c, LocalDate d) {
        return c.getString(R.string.date_dot, d.getYear(), d.getMonthValue(), d.getDayOfMonth());
    }

    public static String weekRange(Context c, LocalDate weekStart) {
        LocalDate end = weekStart.plusDays(6);
        return c.getString(R.string.week_range, weekStart.getMonthValue(), weekStart.getDayOfMonth(),
                end.getMonthValue(), end.getDayOfMonth());
    }

    /** THU 01.07 */
    public static String dayDate(Context c, LocalDate d) {
        return c.getString(R.string.day_date, dayShort(d.getDayOfWeek()), d.getMonthValue(),
                d.getDayOfMonth());
    }

    // ---- 이름 ----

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
            case RECOVERY:
                return c.getString(R.string.type_recovery);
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

    // ---- 처방 ----

    /** 처방의 큰 글자: 39 MIN, 7.2 KM, 400M × 3. 휴식이면 빈 문자열. */
    public static String big(Context c, PlannedWorkout w) {
        switch (w.type()) {
            case EASY:
            case RECOVERY:
                return c.getString(R.string.big_minutes, w.durationMin());
            case LONG:
            case RACE:
                return c.getString(R.string.big_km, km(w.distanceKm()));
            case TEMPO:
                return c.getString(R.string.big_km, km(w.tempoKm()));
            case INTERVAL:
                return c.getString(R.string.big_interval, w.intervalRepMeters(), w.intervalReps());
            default:
                return "";
        }
    }

    /** 요일 목록의 한 줄 설명. */
    public static String rowDetail(Context c, PlannedWorkout w) {
        String fast = pace(w.paceFastSecPerKm());
        switch (w.type()) {
            case EASY:
            case RECOVERY:
                return c.getString(R.string.row_easy,
                        paceRange(c, w.paceFastSecPerKm(), w.paceSlowSecPerKm()), km(w.distanceKm()));
            case LONG:
                return c.getString(R.string.row_long,
                        paceRange(c, w.paceFastSecPerKm(), w.paceSlowSecPerKm()));
            case TEMPO:
                if (w.cruiseRepKm() > 0) {
                    return c.getString(R.string.row_tempo_cruise, fast, km(w.cruiseRepKm()),
                            cruiseReps(w));
                }
                return c.getString(R.string.row_tempo, fast, km(w.distanceKm()));
            case INTERVAL:
                return c.getString(R.string.row_interval, fast, w.recoveryMeters(), km(w.distanceKm()));
            default:
                return "";
        }
    }

    public static int cruiseReps(PlannedWorkout w) {
        return (int) Math.round(w.tempoKm() / w.cruiseRepKm());
    }

    /** 계획 화면의 결과 상태 한 줄. */
    public static String status(Context c, WorkoutResult r) {
        if (r == null) {
            return c.getString(R.string.status_unrecorded);
        }
        if (r.isCompleted()) {
            return r.difficulty() != null
                    ? c.getString(R.string.status_done, difficulty(c, r.difficulty()))
                    : c.getString(R.string.status_done_plain);
        }
        return c.getString(R.string.status_missed, reason(c, r.missReason()));
    }

    // ---- 판정 ----

    public static String head(Context c, Basis b) {
        switch (b) {
            case PAIN:
                return c.getString(R.string.head_pain);
            case STRAIN:
                return c.getString(R.string.head_strain);
            case HARD_SIGNAL:
                return c.getString(R.string.head_hard_signal);
            case ALL_COMFORTABLE:
                return c.getString(R.string.head_all_comfortable);
            case LOW_COMPLETION:
                return c.getString(R.string.head_low_completion);
            case INSUFFICIENT_RECORDS:
                return c.getString(R.string.head_insufficient_records);
            case DIFFICULTY_MISSING:
                return c.getString(R.string.head_difficulty_missing);
            case TAPER:
                return c.getString(R.string.head_taper);
            default:
                return c.getString(R.string.head_partial_week);
        }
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

    // ---- 목표 ----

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
