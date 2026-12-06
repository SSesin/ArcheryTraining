package fr.tirarc.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Vérifie qu'une base créée par la version 1 de l'app s'ouvre en version 2 sans perte. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationTest {
    // Base créée par la version 1 puis ouverte par la version actuelle.
    @Test
    fun version1VersVersion2() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val fichier = ctx.getDatabasePath("migration-test.db")
        fichier.parentFile?.mkdirs()
        fichier.delete()

        // Schéma exact de la version 1, tel que Room l'a créé.
        SQLiteDatabase.openOrCreateDatabase(fichier, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS `seances` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dateJour` INTEGER NOT NULL, `distanceM` INTEGER NOT NULL, `cibleCm` INTEGER NOT NULL, `score` INTEGER NOT NULL, `nbFleches` INTEGER, `notes` TEXT NOT NULL)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `reglages` (`distanceM` INTEGER NOT NULL, `hauteurViseur` TEXT NOT NULL, `deriveViseur` TEXT NOT NULL, `notes` TEXT NOT NULL, `majLe` INTEGER NOT NULL, PRIMARY KEY(`distanceM`))")
            db.execSQL("INSERT INTO seances (dateJour, distanceM, cibleCm, score, nbFleches, notes) VALUES (20000, 18, 40, 540, 60, 'test')")
            db.execSQL("INSERT INTO reglages VALUES (18, '5,2', '2 clics', '', 0)")
            db.version = 1
        }

        val base = Room.databaseBuilder(ctx, AppDatabase::class.java, "migration-test.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        val seances = base.seanceDao().toutes().first()
        assertEquals(1, seances.size)
        assertEquals(540, seances[0].score)
        assertEquals(6, seances[0].flechesParVolee)
        assertEquals("", seances[0].volees)
        assertEquals(32, seances[0].uuid.length)
        assertEquals("5,2", base.reglageDao().pourDistance(18)?.hauteurViseur)
        base.close()
    }
}
