package fr.tirarc.app.data

data class PointProgression(val jour: Long, val moyenneParFleche: Double)

data class Stats(
    val nbSeances: Int,
    val nbFleches: Int,
    val totalPoints: Int,
    /** Moyenne par flèche, calculée sur les séances dont le nombre de flèches est connu. */
    val moyenneParFleche: Double?,
    val moyenneParSeance: Double?,
    val meilleureSeance: Seance?,
    val meilleureVolee: Int?,
    /** Nombre de flèches par valeur (X, 10 … M), pour les volées saisies flèche par flèche. */
    val repartition: Map<String, Int>,
    val progression: List<PointProgression>,
)

fun calculerStats(seances: List<Seance>): Stats {
    var flechesCompt = 0
    var pointsCompt = 0
    val repartition = VALEURS_FLECHE.associateWith { 0 }.toMutableMap()
    var meilleureVolee: Int? = null
    val progression = mutableListOf<PointProgression>()

    for (s in seances.sortedWith(compareBy({ it.dateJour }, { it.id }))) {
        val fl = s.flechesConnues()
        if (fl != null && fl > 0) {
            flechesCompt += fl
            pointsCompt += s.score
            progression += PointProgression(s.dateJour, s.score.toDouble() / fl)
        }
        for (v in decoderVolees(s.volees)) {
            if (meilleureVolee == null || v.total > meilleureVolee) meilleureVolee = v.total
            v.fleches?.forEach { f -> repartition[f] = (repartition[f] ?: 0) + 1 }
        }
    }
    return Stats(
        nbSeances = seances.size,
        nbFleches = flechesCompt,
        totalPoints = seances.sumOf { it.score },
        moyenneParFleche = if (flechesCompt > 0) pointsCompt.toDouble() / flechesCompt else null,
        moyenneParSeance = if (seances.isNotEmpty()) seances.map { it.score }.average() else null,
        meilleureSeance = seances.maxByOrNull { it.score },
        meilleureVolee = meilleureVolee,
        repartition = repartition,
        progression = progression,
    )
}
