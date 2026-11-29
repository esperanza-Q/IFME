package com.example.ifme.data;

import android.content.Context;

import androidx.annotation.VisibleForTesting;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 앱 전체에서 하나만 쓰는 Room DB.
 * 사용법: AppDatabase.get(context).worldDao()
 * DB 작업은 메인 스레드에서 할 수 없으므로 AppDatabase.IO.execute(() -> { ... }) 안에서 호출함.
 */
@Database(entities = {WorldEntity.class, NodeEntity.class}, version = 1, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private static volatile AppDatabase instance;

    public abstract WorldDao worldDao();

    /**
     * 테스트 전용: 파일(ifme.db) 대신 메모리에만 있는 빈 DB로 바꿈. 앱을 종료하면 사라짐.
     * 테스트의 @Before 에서 호출하고, @After 에서 resetForTesting() 으로 정리함.
     */
    @VisibleForTesting
    public static synchronized AppDatabase useInMemoryForTesting(Context context) {
        resetForTesting();
        instance = Room.inMemoryDatabaseBuilder(context.getApplicationContext(), AppDatabase.class)
                .build();
        return instance;
    }

    @VisibleForTesting
    public static synchronized void resetForTesting() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "ifme.db"
                    )
                            // 개발 중: DB 버전(version)을 올리면 기존 데이터를 지우고 새로 만듦.
                            // 엔티티(테이블 구조)를 바꿨다면 @Database 의 version 을 1 올려야 함.
                            // 출시 후 사용자 데이터를 지키려면 이 줄 대신 Migration 을 작성해야 함.
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return instance;
    }
}
