package fr.tirarc.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Seance::class, Reglage::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun seanceDao(): SeanceDao
    abstract fun reglageDao(): ReglageDao

    companion object {
        /** Version 2 : ajout du détail des volées, sans perdre les séances existantes. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE seances ADD COLUMN flechesParVolee INTEGER NOT NULL DEFAULT 6")
                db.execSQL("ALTER TABLE seances ADD COLUMN volees TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Version 3 : identifiant unique par séance pour la sauvegarde en ligne. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE seances ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE seances SET uuid = lower(hex(randomblob(16))) WHERE uuid = ''")
            }
        }

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tirarc.db",
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
