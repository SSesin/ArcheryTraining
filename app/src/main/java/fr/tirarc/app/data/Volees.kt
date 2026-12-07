package fr.tirarc.app.data

/**
 * Une volée : soit le détail flèche par flèche ("X", "10" … "1", "M"), soit seulement le total.
 * Stockée dans la colonne texte `volees` d'une séance : les volées sont séparées par « ; »,
 * une volée détaillée s'écrit « 10,9,X,M », une volée en total seul s'écrit « T45 ».
 */
data class Volee(val fleches: List<String>?, val total: Int) {
    companion object {
        fun detaillee(fleches: List<String>) = Volee(fleches, fleches.sumOf { valeurFleche(it) })
        fun totale(total: Int) = Volee(null, total)
    }
}

/** Valeurs possibles d'une flèche, de la meilleure à la moins bonne. */
val VALEURS_FLECHE = listOf("X", "10", "9", "8", "7", "6", "5", "4", "3", "2", "1", "M")

fun valeurFleche(v: String): Int = when (v) {
    "X" -> 10
    "M" -> 0
    else -> v.toIntOrNull() ?: 0
}

fun encoderVolees(volees: List<Volee>): String = volees.joinToString(";") { v ->
    v.fleches?.joinToString(",") ?: "T${v.total}"
}

fun decoderVolees(texte: String): List<Volee> =
    if (texte.isBlank()) emptyList()
    else texte.split(";").mapNotNull { morceau ->
        when {
            morceau.startsWith("T") -> morceau.drop(1).toIntOrNull()?.let { Volee.totale(it) }
            morceau.isEmpty() -> Volee.detaillee(emptyList())
            else -> Volee.detaillee(morceau.split(","))
        }
    }

/** Format français à 2 décimales, par exemple « 8,67 ». */
fun formatMoyenne(m: Double): String = String.format(java.util.Locale.FRENCH, "%.2f", m)

/** Moyenne par flèche d'une volée, ou null si son nombre de flèches est inconnu. */
fun Volee.moyenne(flechesParVolee: Int): Double? {
    val n = fleches?.size ?: flechesParVolee
    return if (n > 0) total.toDouble() / n else null
}

fun Seance.nbVolees(): Int = decoderVolees(volees).size

/** Moyenne par flèche de la séance (score total / flèches tirées), ou null si inconnue. */
fun Seance.moyenneParFleche(): Double? = flechesConnues()?.takeIf { it > 0 }?.let { score.toDouble() / it }

/** Nombre de flèches tirées : connu si saisi, ou déduit des volées. */
fun Seance.flechesConnues(): Int? {
    val vs = decoderVolees(volees)
    if (vs.isEmpty()) return nbFleches
    return vs.sumOf { it.fleches?.size ?: flechesParVolee }
}
