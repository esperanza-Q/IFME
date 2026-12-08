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

@Database(entities = {WorldEntity.class, NodeEntity.class, RetrospectEntity.class,
        WorldSummaryEntity.class, AiCacheEntity.class}, version = 7, exportSchema = false)
@TypeConverters(Converters.class)
public abstract class AppDatabase extends RoomDatabase {

    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private static volatile AppDatabase instance;

    public abstract WorldDao worldDao();

    public abstract AiCacheDao aiCacheDao();

    static final Migration MIGRATION_5_7 = new Migration(5, 7) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL(CREATE_AI_CACHE);
            db.execSQL(CREATE_AI_CACHE_WORLD_INDEX);
        }
    };

    static final String CREATE_AI_CACHE = "CREATE TABLE IF NOT EXISTS `ai_cache` ("
            + "`api` TEXT NOT NULL, `worldId` INTEGER NOT NULL, `targetId` INTEGER NOT NULL, "
            + "`inputHash` TEXT NOT NULL, `responseJson` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, "
            + "PRIMARY KEY(`api`, `worldId`, `targetId`), "
            + "FOREIGN KEY(`worldId`) REFERENCES `worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )";

    static final String CREATE_AI_CACHE_WORLD_INDEX =
            "CREATE INDEX IF NOT EXISTS `index_ai_cache_worldId` ON `ai_cache` (`worldId`)";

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

    static final Migration MIGRATION_3_4 = new Migration(3, 4) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE retrospects ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0");
        }
    };

    static final Migration MIGRATION_4_5 = new Migration(4, 5) {
        @Override
        public void migrate(SupportSQLiteDatabase db) {
            db.execSQL(CREATE_WORLD_SUMMARIES);
        }
    };

    static final String CREATE_WORLD_SUMMARIES = "CREATE TABLE IF NOT EXISTS `world_summaries` ("
            + "`worldId` INTEGER NOT NULL, `worldTitle` TEXT NOT NULL, `chosenTitle` TEXT NOT NULL, "
            + "`expectScore` INTEGER NOT NULL, `realScore` INTEGER NOT NULL, "
            + "`expectBody` TEXT NOT NULL, `worryBody` TEXT NOT NULL, `oneLine` TEXT NOT NULL, "
            + "`otherTitle` TEXT NOT NULL, `otherScore` INTEGER NOT NULL, "
            + "`chosenBullets` TEXT NOT NULL, `otherBullets` TEXT NOT NULL, "
            + "`chosenTags` TEXT NOT NULL, `otherTags` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, "
            + "PRIMARY KEY(`worldId`), "
            + "FOREIGN KEY(`worldId`) REFERENCES `worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )";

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
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                                    MIGRATION_4_5, MIGRATION_5_7)
                            .build();
                }
            }
        }
        return instance;
    }
}
