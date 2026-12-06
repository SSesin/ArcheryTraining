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

/** Nombre de flèches tirées : connu si saisi, ou déduit des volées. */
fun Seance.flechesConnues(): Int? {
    val vs = decoderVolees(volees)
    if (vs.isEmpty()) return nbFleches
    return vs.sumOf { it.fleches?.size ?: flechesParVolee }
}
