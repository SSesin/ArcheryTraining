package fr.tirarc.app.data

enum class Niveau(val titre: String) { VOLEE("Volées"), SEANCE("Séances"), CARRIERE("Carrière") }

/**
 * Un trophée. Pour les volées et les séances, [test] dit si une volée ou une séance le mérite.
 * Pour la carrière, [progression] renvoie la valeur atteinte, à comparer à [objectif].
 */
class Trophee(
    val id: String,
    val niveau: Niveau,
    val icone: String,
    val nom: String,
    val description: String,
    val objectif: Int = 1,
    /** Trophées d'un même groupe : on ne garde que le meilleur (le premier de la liste). */
    val groupe: String? = null,
    val testVolee: ((Volee) -> Boolean)? = null,
    val testSeance: ((Seance, List<Seance>) -> Boolean)? = null,
    val progression: ((List<Seance>) -> Int)? = null,
)

/** Résultat pour un trophée : combien de fois obtenu, quand la première fois, et la progression. */
data class EtatTrophee(val trophee: Trophee, val nbFois: Int, val premiereFois: Long?, val valeur: Int) {
    val obtenu get() = nbFois > 0
}

private val JAUNE = setOf("X", "10", "9")
private fun Volee.detail() = fleches?.takeIf { it.size >= 3 }
private fun Volee.toutes(cond: (String) -> Boolean) = detail()?.all(cond) == true

/** Volées d'une séance, si elles sont toutes saisies flèche par flèche. */
private fun Seance.voleesDetaillees(): List<Volee>? =
    decoderVolees(volees).takeIf { vs -> vs.isNotEmpty() && vs.all { it.fleches != null } }

private fun Seance.toutesFleches() = decoderVolees(volees).flatMap { it.fleches.orEmpty() }

/** Plus longue suite de jours consécutifs avec au moins une séance. */
fun plusLongueSerie(seances: List<Seance>): Int {
    val jours = seances.map { it.dateJour }.distinct().sorted()
    var meilleur = 0
    var courant = 0
    var precedent: Long? = null
    for (j in jours) {
        courant = if (precedent != null && j == precedent + 1) courant + 1 else 1
        meilleur = maxOf(meilleur, courant)
        precedent = j
    }
    return meilleur
}

private fun paliers(
    prefixe: String, icone: String, valeurs: List<Int>, nom: (Int) -> String, desc: (Int) -> String,
    calcul: (List<Seance>) -> Int,
) = valeurs.map { v ->
    Trophee("$prefixe$v", Niveau.CARRIERE, icone, nom(v), desc(v), objectif = v, progression = calcul)
}

val TROPHEES: List<Trophee> = listOf(
    // ---------- Volées (saisies flèche par flèche, au moins 3 flèches) ----------
    // Une volée ne reçoit qu'un seul de ces trophées : le meilleur (ordre de la liste).
    Trophee("volee_mouche", Niveau.VOLEE, "🎯", "Plein centre", "Toutes les flèches dans le X",
        groupe = "volee", testVolee = { v -> v.toutes { it == "X" } }),
    Trophee("volee_parfaite", Niveau.VOLEE, "💯", "Volée parfaite", "Toutes les flèches à 10 ou X",
        groupe = "volee", testVolee = { v -> v.toutes { it == "10" || it == "X" } }),
    Trophee("volee_jaune", Niveau.VOLEE, "🟡", "Volée jaune", "Toutes les flèches dans le jaune (9, 10 ou X)",
        groupe = "volee", testVolee = { v -> v.toutes { it in JAUNE } }),
    Trophee("volee_rouge", Niveau.VOLEE, "🔴", "Volée rouge", "Toutes les flèches dans le rouge ou mieux (7 et plus)",
        groupe = "volee", testVolee = { v -> v.toutes { valeurFleche(it) >= 7 } }),
    Trophee("volee_bleue", Niveau.VOLEE, "🔵", "Volée bleue", "Toutes les flèches dans le bleu ou mieux (5 et plus)",
        groupe = "volee", testVolee = { v -> v.toutes { valeurFleche(it) >= 5 } }),
    Trophee("volee_blanche", Niveau.VOLEE, "⚪", "Volée sur la cible", "Aucune flèche hors de la cible dans la volée",
        groupe = "volee", testVolee = { v -> v.toutes { it != "M" } }),

    // ---------- Séances ----------
    // Une séance ne reçoit qu'un seul de ces trois trophées : le meilleur.
    Trophee("seance_or", Niveau.SEANCE, "🏅", "Séance en or",
        "Toutes les flèches de la séance dans le jaune (au moins 2 volées)", groupe = "seance_couleur",
        testSeance = { s, _ -> s.voleesDetaillees()?.let { vs -> vs.size >= 2 && vs.all { v -> v.fleches!!.all { it in JAUNE } } } == true }),
    Trophee("seance_rouge", Niveau.SEANCE, "❤️", "Séance rouge",
        "Toutes les flèches de la séance dans le rouge ou mieux (au moins 2 volées)", groupe = "seance_couleur",
        testSeance = { s, _ -> s.voleesDetaillees()?.let { vs -> vs.size >= 2 && vs.all { v -> v.fleches!!.all { valeurFleche(it) >= 7 } } } == true }),
    Trophee("seance_sans_rate", Niveau.SEANCE, "✅", "Séance sans raté",
        "Aucune flèche hors de la cible de toute la séance (volées saisies flèche par flèche)", groupe = "seance_couleur",
        testSeance = { s, _ -> s.voleesDetaillees()?.all { v -> v.fleches!!.none { it == "M" } } == true }),
    // Idem pour les moyennes : 9 l'emporte sur 8.
    Trophee("seance_moy9", Niveau.SEANCE, "🌟", "Moyenne de 9", "Moyenne de 9 ou plus par flèche sur une séance d'au moins 12 flèches",
        groupe = "seance_moyenne",
        testSeance = { s, _ -> (s.flechesConnues() ?: 0) >= 12 && (s.moyenneParFleche() ?: 0.0) >= 9.0 }),
    Trophee("seance_moy8", Niveau.SEANCE, "⭐", "Moyenne de 8", "Moyenne de 8 ou plus (et moins de 9) par flèche sur une séance d'au moins 12 flèches",
        groupe = "seance_moyenne",
        testSeance = { s, _ -> (s.flechesConnues() ?: 0) >= 12 && (s.moyenneParFleche() ?: 0.0) >= 8.0 }),
    Trophee("seance_reguliere", Niveau.SEANCE, "📏", "Métronome",
        "Au moins 4 volées dont les totaux ne s'écartent pas de plus de 5 points",
        testSeance = { s, _ ->
            val totaux = decoderVolees(s.volees).map { it.total }
            totaux.size >= 4 && totaux.max() - totaux.min() <= 5
        }),
    Trophee("seance_72", Niveau.SEANCE, "🏹", "Grand tir", "Au moins 72 flèches tirées dans la séance",
        testSeance = { s, _ -> (s.flechesConnues() ?: 0) >= 72 }),
    Trophee("seance_record", Niveau.SEANCE, "🏆", "Record personnel",
        "Meilleure moyenne par flèche jamais faite à cette distance et sur cette cible (à partir de la 2e séance)",
        testSeance = { s, avant ->
            val moy = s.moyenneParFleche()
            val precedentes = avant.filter { it.distanceM == s.distanceM && it.cibleCm == s.cibleCm }
                .mapNotNull { it.moyenneParFleche() }
            moy != null && precedentes.isNotEmpty() && moy > precedentes.max()
        }),
) +
    // ---------- Carrière ----------
    paliers("fleches_", "🪶", listOf(100, 500, 1000, 5000, 10000),
        { "$it flèches" }, { "Tirer $it flèches au total" }) { ss -> ss.sumOf { it.flechesConnues() ?: 0 } } +
    paliers("seances_", "📅", listOf(10, 50, 100, 250),
        { "$it séances" }, { "Enregistrer $it séances d'entraînement" }) { it.size } +
    paliers("x_", "✖️", listOf(10, 100, 500),
        { "$it X" }, { "Placer $it flèches dans le X" }) { ss -> ss.sumOf { s -> s.toutesFleches().count { it == "X" } } } +
    paliers("serie_", "🔥", listOf(3, 7),
        { "Série de $it jours" }, { "S'entraîner $it jours de suite" }) { plusLongueSerie(it) } +
    paliers("distances_", "🧭", listOf(3, 5),
        { "$it distances" }, { "S'entraîner à $it distances différentes" }) { ss -> ss.map { it.distanceM }.distinct().size } +
    paliers("points_", "💰", listOf(10_000, 100_000),
        { "${"%,d".format(it).replace(',', ' ')} points" }, { "Marquer ${"%,d".format(it).replace(',', ' ')} points au total" }) { ss -> ss.sumOf { it.score } }

/** Garde, dans chaque groupe, seulement le premier trophée (le meilleur). */
private fun List<Trophee>.meilleursParGroupe() = distinctBy { it.groupe ?: it.id }

/** Trophées de volée et de séance obtenus par une séance, avec le nombre de fois. */
private fun gagnes(s: Seance, avant: List<Seance>): Map<String, Int> {
    val compte = mutableMapOf<String, Int>()
    for (v in decoderVolees(s.volees)) {
        TROPHEES.filter { it.testVolee?.invoke(v) == true }.meilleursParGroupe()
            .forEach { compte[it.id] = (compte[it.id] ?: 0) + 1 }
    }
    TROPHEES.filter { it.testSeance?.invoke(s, avant) == true }.meilleursParGroupe()
        .forEach { compte[it.id] = (compte[it.id] ?: 0) + 1 }
    return compte
}

/** Trophées de volée et de séance obtenus par une séance donnée ([avant] = séances antérieures). */
fun tropheesDeSeance(s: Seance, avant: List<Seance>): List<Pair<Trophee, Int>> {
    val g = gagnes(s, avant)
    return TROPHEES.mapNotNull { t -> g[t.id]?.let { t to it } }
}

private val ordreChrono = compareBy<Seance>({ it.dateJour }, { it.id })

/** État de tous les trophées pour l'ensemble des séances. */
fun calculerTrophees(seances: List<Seance>): List<EtatTrophee> {
    val triees = seances.sortedWith(ordreChrono)
    val parSeance = triees.mapIndexed { i, s -> gagnes(s, triees.subList(0, i)) }
    return TROPHEES.map { t ->
        when (t.niveau) {
            Niveau.CARRIERE -> {
                val calc = t.progression!!
                // Date d'obtention : première séance où le cumul atteint l'objectif.
                // Les cumuls ne font que croître : recherche par dichotomie.
                val total = calc(triees)
                var date: Long? = null
                if (total >= t.objectif) {
                    var bas = 0
                    var haut = triees.lastIndex
                    while (bas < haut) {
                        val milieu = (bas + haut) / 2
                        if (calc(triees.subList(0, milieu + 1)) >= t.objectif) haut = milieu else bas = milieu + 1
                    }
                    date = triees[bas].dateJour
                }
                EtatTrophee(t, if (date != null) 1 else 0, date, total)
            }
            else -> {
                var nb = 0
                var date: Long? = null
                parSeance.forEachIndexed { i, g ->
                    val n = g[t.id] ?: 0
                    if (n > 0 && date == null) date = triees[i].dateJour
                    nb += n
                }
                EtatTrophee(t, nb, date, nb)
            }
        }
    }
}

/** Trophées qui n'étaient pas encore obtenus avec [avant] et le sont avec [apres]. */
fun nouveauxTrophees(avant: List<Seance>, apres: List<Seance>): List<Trophee> {
    val deja = calculerTrophees(avant).filter { it.obtenu }.map { it.trophee.id }.toSet()
    return calculerTrophees(apres).filter { it.obtenu && it.trophee.id !in deja }.map { it.trophee }
}
