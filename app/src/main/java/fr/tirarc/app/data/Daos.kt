package fr.tirarc.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SeanceDao {
    @Query("SELECT * FROM seances ORDER BY dateJour DESC, id DESC")
    fun toutes(): Flow<List<Seance>>

    @Query("SELECT * FROM seances WHERE id = :id")
    suspend fun parId(id: Long): Seance?

    @Query("SELECT * FROM seances")
    suspend fun liste(): List<Seance>

    @Query("SELECT * FROM seances WHERE uuid = :uuid")
    suspend fun parUuid(uuid: String): Seance?

    @Upsert
    suspend fun enregistrer(seance: Seance)

    @Delete
    suspend fun supprimer(seance: Seance)
}

@Dao
interface ReglageDao {
    @Query("SELECT * FROM reglages ORDER BY distanceM ASC")
    fun tous(): Flow<List<Reglage>>

    @Query("SELECT * FROM reglages WHERE distanceM = :distanceM")
    suspend fun pourDistance(distanceM: Int): Reglage?

    @Upsert
    suspend fun enregistrer(reglage: Reglage)

    @Delete
    suspend fun supprimer(reglage: Reglage)
}
