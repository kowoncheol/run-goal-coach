package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 한 주 훈련 계획 생성 (docs/training-rules.md 4~7장). */
public final class WeeklyPlanner {

    private WeeklyPlanner() {
    }

    public static WeeklyPlan plan(PlanRequest req) {
        return new Run(req).plan();
    }

    /** 한 번의 계획 생성에 필요한 계산 상태. */
    private static final class Run {
        private final PlanRequest req;
        private final TrainingPaces paces;
        private final LocalDate weekStart;
        private Phase phase;
        /** 기초기에서 강화기로 넘어가는 첫 주인지 (10.3절). */
        private boolean transitionWeek;
        /** 급증 방지 규칙에 따른 1회 최대 거리(km) (5.2절). */
        private final double spikeLimitKm;

        Run(PlanRequest req) {
            this.req = req;
            this.paces = TrainingPaces.of(req.vdot,
                    req.history != null ? req.history.paceOffsetSec : 0);
            this.weekStart = monday(req.planDate);
            decidePhase();
            this.spikeLimitKm = Math.max(req.longestRecentKm * Rules.SPIKE_FACTOR,
                    paces.easyKmForMinutes(Rules.MIN_EASY_MIN));
        }

        WeeklyPlan plan() {
            double baseVolume = baseVolume();
            double weekKm = baseVolume * taperFactor() * proration();

            Map<DayOfWeek, WorkoutType> slots = placeSlots(candidateDays());
            int trainingDays = slots.size();

            Map<DayOfWeek, PlannedWorkout> byDay = new EnumMap<>(DayOfWeek.class);
            double usedKm = 0;
            List<DayOfWeek> easyDays = new ArrayList<>();
            for (Map.Entry<DayOfWeek, WorkoutType> e : slots.entrySet()) {
                LocalDate date = dateOf(e.getKey());
                PlannedWorkout w;
                switch (e.getValue()) {
                    case LONG:
                        w = longRun(date, weekKm, trainingDays);
                        break;
                    case RACE:
                        w = PlannedWorkout.on(date, WorkoutType.RACE)
                                .distanceKm(req.raceDistance.meters() / 1000.0)
                                .build();
                        byDay.put(e.getKey(), w);
                        continue;
                    case INTERVAL:
                        w = interval(date, weekKm);
                        if (w == null) {
                            w = tempo(date, weekKm);
                        }
                        if (w == null) {
                            easyDays.add(e.getKey());
                            continue;
                        }
                        break;
                    case TEMPO:
                        w = tempo(date, weekKm);
                        if (w == null) {
                            easyDays.add(e.getKey());
                            continue;
                        }
                        break;
                    default:
                        easyDays.add(e.getKey());
                        continue;
                }
                byDay.put(e.getKey(), w);
                usedKm += w.distanceKm();
            }
            fillEasy(byDay, easyDays, weekKm - usedKm, easyCapKm(weekKm, trainingDays));

            List<PlannedWorkout> week = new ArrayList<>();
            for (DayOfWeek d : DayOfWeek.values()) {
                PlannedWorkout w = byDay.get(d);
                week.add(w != null ? w : PlannedWorkout.on(dateOf(d), WorkoutType.REST).build());
            }
            boolean partial = proration() < 1.0;
            WeeklyPlan plan = new WeeklyPlan(weekStart, phase, baseVolume, week, partial);
            // 한도 때문에 기준 거리를 다 채우지 못했으면 실제 계획 거리를 다음 주 기준으로 삼는다 (10.4절).
            // 반올림 때문에 생기는 작은 차이는 무시한다.
            if (!isTaper() && proration() >= 1.0
                    && plan.totalKm() < baseVolume - Rules.BASE_SHORTFALL_TOLERANCE_KM) {
                plan = new WeeklyPlan(weekStart, phase, plan.totalKm(), week, false);
            }
            return plan;
        }

        // ---- 단계와 훈련량 ----

        private void decidePhase() {
            LocalDate raceWeek = monday(req.raceDate);
            long weeksLeft = weeksBetween(weekStart, raceWeek);
            if (weeksLeft <= 0) {
                phase = Phase.RACE_WEEK;
                return;
            }
            if (weeksLeft == 1) {
                phase = Phase.TAPER;
                return;
            }
            LocalDate programWeek = monday(req.programStart);
            long trainWeeks = weeksBetween(programWeek, raceWeek) - Rules.TAPER_WEEKS;
            long baseWeeks = trainWeeks < Rules.MIN_WEEKS_FOR_BASE
                    ? 0 : (long) Math.floor(trainWeeks * Rules.BASE_SHARE);
            long index = weeksBetween(programWeek, weekStart);
            phase = index < baseWeeks ? Phase.BASE : Phase.BUILD;
            transitionWeek = baseWeeks > 0 && index == baseWeeks;
        }

        private boolean isTaper() {
            return phase == Phase.TAPER || phase == Phase.RACE_WEEK;
        }

        /** 지난 계획 주와 이번 주 사이에 계획이 없던 주 수. 첫 계획이면 -1. */
        private long gapWeeks() {
            if (req.history == null) {
                return -1;
            }
            return weeksBetween(monday(req.history.lastWeekStart), weekStart) - 1;
        }

        /** 지난주 판정이 그대로 이어지는지 (공백 없음, 테이퍼 아님). */
        private boolean judgmentApplies() {
            return gapWeeks() == 0 && !isTaper();
        }

        /** 테이퍼·주 중간 보정 전의 훈련량 기준 (5.3절, 10.3절). */
        private double baseVolume() {
            TrainingHistory h = req.history;
            if (h == null) {
                return req.usualWeeklyKm > 0 ? req.usualWeeklyKm : Rules.MIN_WEEKLY_KM;
            }
            if (gapWeeks() >= 2) {
                return h.lastBaseVolumeKm * Rules.GAP_RESTART_FACTOR;
            }
            if (!judgmentApplies()) {
                return h.lastBaseVolumeKm;
            }
            switch (h.lastAdjustment) {
                case INCREASE:
                    return transitionWeek ? h.lastBaseVolumeKm
                            : h.lastBaseVolumeKm * (1 + Rules.WEEKLY_INCREASE);
                case DECREASE:
                    return h.lastBaseVolumeKm * (1 - Rules.DECREASE_CUT);
                case RECOVER:
                    return h.lastBaseVolumeKm * (1 - Rules.RECOVER_CUT);
                default:
                    return h.lastBaseVolumeKm;
            }
        }

        /** 테이퍼 훈련량 비율 (4.2절). */
        private double taperFactor() {
            if (phase == Phase.TAPER) {
                return 1 - Rules.TAPER_FIRST_CUT;
            }
            if (phase == Phase.RACE_WEEK) {
                return 1 - Rules.TAPER_RACE_WEEK_CUT;
            }
            return 1;
        }

        /** 주 중간에 시작하면 남은 일수만큼 줄인다 (6.3절). */
        private double proration() {
            long daysLeft = ChronoUnit.DAYS.between(req.planDate, weekStart.plusDays(7));
            return Math.min(1.0, daysLeft / 7.0);
        }

        private boolean recovering() {
            return judgmentApplies() && req.history.lastAdjustment == Adjustment.RECOVER;
        }

        // ---- 요일 배치 (6.1절) ----

        private List<DayOfWeek> candidateDays() {
            List<DayOfWeek> days = new ArrayList<>();
            for (DayOfWeek d : DayOfWeek.values()) {
                LocalDate date = dateOf(d);
                // 대회 주에는 대회 전날부터 훈련을 넣지 않는다.
                boolean beforeRace = phase != Phase.RACE_WEEK
                        || date.isBefore(req.raceDate.minusDays(1));
                if (req.availableDays.contains(d) && !date.isBefore(req.planDate) && beforeRace) {
                    days.add(d);
                }
            }
            return days;
        }

        private Map<DayOfWeek, WorkoutType> placeSlots(List<DayOfWeek> candidates) {
            Map<DayOfWeek, WorkoutType> slots = new EnumMap<>(DayOfWeek.class);
            if (phase == Phase.RACE_WEEK && !req.raceDate.isAfter(weekStart.plusDays(6))) {
                slots.put(req.raceDate.getDayOfWeek(), WorkoutType.RACE);
            }
            int n = Math.min(candidates.size(), Rules.MAX_TRAINING_DAYS);
            int limit = n + slots.size();
            if (n == 0) {
                return slots;
            }
            if (n == 1) {
                slots.put(candidates.get(0), WorkoutType.EASY);
                return slots;
            }

            DayOfWeek longDay = candidates.contains(DayOfWeek.SUNDAY) ? DayOfWeek.SUNDAY
                    : candidates.contains(DayOfWeek.SATURDAY) ? DayOfWeek.SATURDAY
                    : candidates.get(candidates.size() - 1);
            // 대회 주에는 긴 거리 달리기 대신 가벼운 달리기를 한다.
            slots.put(longDay, phase == Phase.RACE_WEEK ? WorkoutType.EASY : WorkoutType.LONG);

            List<WorkoutType> quality = qualityTypes(n);
            for (WorkoutType type : quality) {
                DayOfWeek day = farthestFromHardDays(candidates, slots);
                if (day != null) {
                    slots.put(day, type);
                }
            }

            for (DayOfWeek d : candidates) {
                if (slots.size() >= limit) {
                    break;
                }
                if (!slots.containsKey(d)) {
                    slots.put(d, WorkoutType.EASY);
                }
            }
            return slots;
        }

        /** 이번 주 질 훈련 유형. 강화기 이후에는 지난주와 번갈아 배치한다. */
        private List<WorkoutType> qualityTypes(int n) {
            List<WorkoutType> types = new ArrayList<>();
            if (recovering()) {
                return types;
            }
            if (phase == Phase.BASE) {
                if (n >= 3) {
                    types.add(WorkoutType.TEMPO);
                }
                return types;
            }
            boolean lastWasTempo = req.history != null
                    && req.history.lastQualityType == WorkoutType.TEMPO;
            WorkoutType first = lastWasTempo ? WorkoutType.INTERVAL : WorkoutType.TEMPO;
            types.add(first);
            if (n >= 5 && phase != Phase.RACE_WEEK) {
                types.add(first == WorkoutType.TEMPO ? WorkoutType.INTERVAL : WorkoutType.TEMPO);
            }
            return types;
        }

        /** 힘든 훈련과 붙어 있지 않은 날 중 가장 멀리 떨어진 날. 없으면 null. */
        private DayOfWeek farthestFromHardDays(List<DayOfWeek> candidates,
                                               Map<DayOfWeek, WorkoutType> slots) {
            DayOfWeek best = null;
            int bestGap = 1;
            for (DayOfWeek d : candidates) {
                if (slots.containsKey(d)) {
                    continue;
                }
                int gap = Integer.MAX_VALUE;
                for (Map.Entry<DayOfWeek, WorkoutType> e : slots.entrySet()) {
                    if (e.getValue().isHard()) {
                        gap = Math.min(gap, circularGap(d, e.getKey()));
                    }
                }
                if (gap > bestGap) {
                    best = d;
                    bestGap = gap;
                }
            }
            return best;
        }

        // ---- 훈련별 거리 (5장, 7장) ----

        /** 긴 거리 달리기 거리: 주간 비율, 거리별 최대치, 급증 방지 한도 중 가장 작은 값. */
        private double longRunKm(double weekKm, int trainingDays) {
            double share = trainingDays >= 4 ? Rules.LONG_SHARE_FREQUENT : Rules.LONG_SHARE_INFREQUENT;
            double cap = req.raceDistance == RaceDistance.HALF ? Rules.HALF_LONG_MAX_KM
                    : paces.easyKmForMinutes(Rules.TEN_K_LONG_MAX_MIN);
            return Math.min(Math.min(weekKm * share, cap), spikeLimitKm);
        }

        /** 가벼운 달리기 1회 최대 거리: 긴 거리 달리기의 75%, 대회 주는 30분. */
        private double easyCapKm(double weekKm, int trainingDays) {
            if (phase == Phase.RACE_WEEK) {
                return paces.easyKmForMinutes(Rules.RACE_WEEK_EASY_MAX_MIN);
            }
            return longRunKm(weekKm, trainingDays) * Rules.EASY_TO_LONG_RATIO;
        }

        private PlannedWorkout longRun(LocalDate date, double weekKm, int trainingDays) {
            double km = longRunKm(weekKm, trainingDays);
            return PlannedWorkout.on(date, WorkoutType.LONG)
                    .distanceKm(km)
                    .pace(paces.easyFastSecPerKm(), paces.easySlowSecPerKm())
                    .build();
        }

        /** 급증 방지 한도 안에 지속주 최소 거리가 들어가지 않으면 null. */
        private PlannedWorkout tempo(LocalDate date, double weekKm) {
            double warmKm = paces.easyKmForMinutes(2 * Rules.WARMUP_MIN);
            double core = weekKm * Rules.TEMPO_SHARE;
            if (isTaper()) {
                // 테이퍼 중에도 강도와 빈도는 유지한다 (4.2절).
                core = Math.max(core, Rules.MIN_TEMPO_KM);
            }
            core = Math.min(core, spikeLimitKm - warmKm);
            if (core < Rules.MIN_TEMPO_KM) {
                return null;
            }
            return PlannedWorkout.on(date, WorkoutType.TEMPO)
                    .distanceKm(core + warmKm)
                    .warmupMin(Rules.WARMUP_MIN)
                    .tempo(core, 0)
                    .pace(paces.thresholdSecPerKm(), paces.thresholdSecPerKm())
                    .build();
        }

        /** 인터벌 총량이 최소 횟수에 못 미치거나 급증 방지 한도를 넘으면 null (7.3절). */
        private PlannedWorkout interval(LocalDate date, double weekKm) {
            double capKm = Math.min(Rules.INTERVAL_MAX_KM, weekKm * Rules.INTERVAL_SHARE);
            IntervalStage stage = IntervalStage.ONE;
            int reps = IntervalStage.ONE.minReps;
            TrainingHistory h = req.history;
            if (isTaper()) {
                // 테이퍼 중에는 지금 단계의 최소 횟수로 강도만 유지한다 (4.2절).
                if (h != null && h.intervalReps > 0) {
                    stage = IntervalStage.of(h.intervalStage);
                }
                reps = stage.minReps;
            } else if (h != null && h.intervalReps > 0) {
                stage = IntervalStage.of(h.intervalStage);
                reps = h.intervalReps;
                if (h.lastIntervalDifficulty == Difficulty.VERY_HARD) {
                    reps = Math.max(stage.minReps, reps - 1);
                } else if (h.lastIntervalDifficulty != null
                        && h.lastIntervalDifficulty != Difficulty.HARD) {
                    // 난이도를 기록하지 않았으면 늘리지 않는다.
                    reps++;
                }
                if (reps > stage.maxReps) {
                    IntervalStage next = stage.next();
                    if (next != stage && next.fitsRepTimeLimit(paces)) {
                        stage = next;
                        reps = next.minReps;
                    } else {
                        reps = stage.maxReps;
                    }
                }
            }
            while (!isTaper() && stage != IntervalStage.ONE && stage.minReps * stage.repMeters / 1000.0 > capKm) {
                stage = stage.previous();
                reps = stage.maxReps;
            }
            if (!isTaper()) {
                reps = Math.min(reps, (int) Math.floor(capKm * 1000 / stage.repMeters + 1e-9));
            }

            double warmKm = paces.easyKmForMinutes(2 * Rules.WARMUP_MIN);
            while (reps >= stage.minReps && warmKm + sessionKm(stage, reps) > spikeLimitKm) {
                reps--;
            }
            if (reps < stage.minReps) {
                return null;
            }
            double pace = stage.paceSecPerKm(paces);
            double recoverySec = stage.recoveryMeters / 1000.0 * paces.easyMidSecPerKm();
            return PlannedWorkout.on(date, WorkoutType.INTERVAL)
                    .distanceKm(warmKm + sessionKm(stage, reps))
                    .warmupMin(Rules.WARMUP_MIN)
                    .pace(pace, pace)
                    .interval(stage.number, stage.repMeters, reps, stage.recoveryMeters, recoverySec)
                    .build();
        }

        /** 빠른 구간과 그 사이 회복 조깅을 합한 거리(km). */
        private double sessionKm(IntervalStage stage, int reps) {
            return (reps * stage.repMeters + (reps - 1) * stage.recoveryMeters) / 1000.0;
        }

        /**
         * 남은 거리를 가벼운 달리기 날에 나눈다 (6.2절).
         * 질 훈련·긴 거리 다음 날은 회복 달리기로 다른 날의 70% 길이만 뛴다.
         * 한 번이라도 최소 20분이 안 되면 뒤쪽 날부터 휴식으로 바꾼다.
         */
        private void fillEasy(Map<DayOfWeek, PlannedWorkout> byDay, List<DayOfWeek> easyDays,
                              double remainingKm, double capKm) {
            double maxKm = Math.min(spikeLimitKm, capKm);
            double minKm = paces.easyKmForMinutes(Rules.MIN_EASY_MIN);
            List<DayOfWeek> days = new ArrayList<>(easyDays);
            while (!days.isEmpty()) {
                int recovery = 0;
                for (DayOfWeek d : days) {
                    if (afterHardDay(d, byDay)) {
                        recovery++;
                    }
                }
                int easy = days.size() - recovery;
                double recoveryKm;
                double easyKm;
                if (easy == 0) {
                    recoveryKm = remainingKm / recovery;
                    easyKm = 0;
                } else {
                    double unit = remainingKm / (easy + recovery * Rules.RECOVERY_SHARE);
                    recoveryKm = Math.max(unit * Rules.RECOVERY_SHARE, minKm);
                    easyKm = (remainingKm - recovery * recoveryKm) / easy;
                }
                boolean fits = (recovery == 0 || recoveryKm >= minKm) && (easy == 0 || easyKm >= minKm);
                if (fits) {
                    for (DayOfWeek d : days) {
                        boolean isRecovery = afterHardDay(d, byDay);
                        byDay.put(d, easyRun(d, Math.min(isRecovery ? recoveryKm : easyKm, maxKm),
                                isRecovery));
                    }
                    return;
                }
                days.remove(days.size() - 1);
            }
        }

        private PlannedWorkout easyRun(DayOfWeek d, double km, boolean recovery) {
            int minutes = (int) Math.floor(paces.easyMinutesForKm(km) + 1e-9);
            minutes = Math.max(minutes, (int) Rules.MIN_EASY_MIN);
            return PlannedWorkout.on(dateOf(d), recovery ? WorkoutType.RECOVERY : WorkoutType.EASY)
                    .durationMin(minutes)
                    .distanceKm(paces.easyKmForMinutes(minutes))
                    .pace(recovery ? paces.recoveryFastSecPerKm() : paces.easyFastSecPerKm(),
                            recovery ? paces.recoverySlowSecPerKm() : paces.easySlowSecPerKm())
                    .build();
        }

        /** 전날(주가 이어진다고 보고 일요일 다음은 월요일) 질 훈련이나 긴 거리 달리기가 있는지. */
        private boolean afterHardDay(DayOfWeek d, Map<DayOfWeek, PlannedWorkout> byDay) {
            PlannedWorkout prev = byDay.get(d.minus(1));
            return prev != null && prev.type().isHard();
        }

        // ---- 날짜 ----

        private LocalDate dateOf(DayOfWeek d) {
            return weekStart.plusDays(d.getValue() - 1);
        }
    }

    /** 주가 반복된다고 보고 두 요일 사이의 짧은 쪽 간격(일). 일요일과 다음 월요일은 1. */
    static int circularGap(DayOfWeek a, DayOfWeek b) {
        int diff = Math.abs(a.getValue() - b.getValue());
        return Math.min(diff, 7 - diff);
    }

    static LocalDate monday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    static long weeksBetween(LocalDate fromMonday, LocalDate toMonday) {
        return ChronoUnit.WEEKS.between(fromMonday, toMonday);
    }
}
