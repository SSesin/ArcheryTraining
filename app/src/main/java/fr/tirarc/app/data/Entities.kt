package fr.tirarc.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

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
    /** Nombre de flèches par volée (6 par défaut). */
    @ColumnInfo(defaultValue = "6") val flechesParVolee: Int = 6,
    /** Détail des volées, voir [decoderVolees]. Vide si seul le score total a été saisi. */
    @ColumnInfo(defaultValue = "''") val volees: String = "",
    /** Identifiant unique, utilisé pour la sauvegarde en ligne. */
    @ColumnInfo(defaultValue = "''") val uuid: String = UUID.randomUUID().toString(),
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
