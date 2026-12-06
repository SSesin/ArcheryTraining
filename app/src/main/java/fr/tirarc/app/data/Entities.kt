package fr.tirarc.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Une séance d'entraînement. La date est stockée en nombre de jours depuis le 1er janvier 1970. */
@Entity(tableName = "seances")
data class Seance(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateJour: Long,
    val distanceM: Int,
    val cibleCm: Int,
    val score: Int,
    val nbFleches: Int? = null,
    val notes: String = "",
)

/** Le réglage de l'arc pour une distance donnée (une seule fiche par distance). */
@Entity(tableName = "reglages")
data class Reglage(
    @PrimaryKey val distanceM: Int,
    val hauteurViseur: String = "",
    val deriveViseur: String = "",
    val notes: String = "",
    val majLe: Long = System.currentTimeMillis(),
)
