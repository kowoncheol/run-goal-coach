package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CoachDao {

    // ---- 목표 ----

    @Query("SELECT * FROM goal WHERE id = 1")
    GoalEntity goal();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveGoal(GoalEntity goal);

    // ---- 계획 ----

    @Query("SELECT * FROM weekly_plan WHERE weekStartEpochDay = :weekStart")
    PlanEntity plan(long weekStart);

    @Query("SELECT * FROM weekly_plan WHERE weekStartEpochDay < :weekStart "
            + "ORDER BY weekStartEpochDay DESC LIMIT 1")
    PlanEntity planBefore(long weekStart);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void savePlan(PlanEntity plan);

    @Query("SELECT * FROM weekly_plan ORDER BY weekStartEpochDay")
    List<PlanEntity> allPlans();

    @Query("SELECT * FROM planned_workout WHERE weekStartEpochDay = :weekStart "
            + "ORDER BY dateEpochDay")
    List<WorkoutEntity> workouts(long weekStart);

    @Insert
    void insertWorkouts(List<WorkoutEntity> workouts);

    @Query("DELETE FROM weekly_plan WHERE weekStartEpochDay >= :weekStart")
    void deletePlansFrom(long weekStart);

    @Query("DELETE FROM planned_workout WHERE weekStartEpochDay >= :weekStart")
    void deleteWorkoutsFrom(long weekStart);

    // ---- 결과 ----

    @Query("SELECT * FROM workout_result WHERE dateEpochDay BETWEEN :from AND :to")
    List<ResultEntity> results(long from, long to);

    @Query("SELECT * FROM workout_result")
    List<ResultEntity> allResults();

    @Query("SELECT * FROM workout_result WHERE dateEpochDay = :date")
    ResultEntity result(long date);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveResult(ResultEntity result);

    @Query("DELETE FROM workout_result WHERE dateEpochDay = :date")
    void deleteResult(long date);

    @Query("SELECT MAX(distanceKm) FROM workout_result "
            + "WHERE completed = 1 AND dateEpochDay BETWEEN :from AND :to")
    Double longestCompleted(long from, long to);

    // ---- 피드백 ----

    @Query("SELECT * FROM weekly_feedback WHERE weekStartEpochDay = :weekStart")
    FeedbackEntity feedback(long weekStart);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void saveFeedback(FeedbackEntity feedback);

    @Query("DELETE FROM weekly_feedback WHERE weekStartEpochDay >= :weekStart")
    void deleteFeedbackFrom(long weekStart);

    // ---- 전체 초기화 ----

    @Query("DELETE FROM goal")
    void deleteGoal();

    @Query("DELETE FROM weekly_plan")
    void deleteAllPlans();

    @Query("DELETE FROM planned_workout")
    void deleteAllWorkouts();

    @Query("DELETE FROM workout_result")
    void deleteAllResults();

    @Query("DELETE FROM weekly_feedback")
    void deleteAllFeedback();
}
