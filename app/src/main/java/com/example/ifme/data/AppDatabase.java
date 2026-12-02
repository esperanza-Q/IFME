package com.example.ifme.data;

import android.content.Context;

import androidx.annotation.VisibleForTesting;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {WorldEntity.class, NodeEntity.class, RetrospectEntity.class}, version = 3, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private static volatile AppDatabase instance;

    public abstract WorldDao worldDao();

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE nodes ADD COLUMN selectedAt INTEGER");
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL(CREATE_RETROSPECTS);
        }
    };

    static final String CREATE_RETROSPECTS = "CREATE TABLE IF NOT EXISTS `retrospects` ("
            + "`nodeId` INTEGER NOT NULL, `values` TEXT NOT NULL, `customValue` TEXT NOT NULL, "
            + "`gain` TEXT NOT NULL, `hardship` TEXT NOT NULL, `loss` TEXT NOT NULL, "
            + "`satisfaction` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, "
            + "PRIMARY KEY(`nodeId`), "
            + "FOREIGN KEY(`nodeId`) REFERENCES `nodes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )";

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
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return instance;
    }
}
