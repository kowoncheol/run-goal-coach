package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
        entities = {GoalEntity.class, PlanEntity.class, WorkoutEntity.class,
                ResultEntity.class, FeedbackEntity.class},
        version = 1,
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    private static volatile AppDatabase instance;

    public abstract CoachDao dao();

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "run_goal_coach.db").build();
                }
            }
        }
        return instance;
    }

    /** 테스트에서 실제 파일 대신 메모리 DB를 쓰도록 바꾼다. */
    static void replaceForTests(AppDatabase db) {
        synchronized (AppDatabase.class) {
            if (instance != null && instance != db) {
                instance.close();
            }
            instance = db;
        }
    }
}
