package fr.tirarc.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoleesTest {
    @Test
    fun encodageAllerRetour() {
        val volees = listOf(
            Volee.detaillee(listOf("X", "10", "9", "8", "M", "1")),
            Volee.totale(45),
        )
        val texte = encoderVolees(volees)
        assertEquals("X,10,9,8,M,1;T45", texte)
        assertEquals(volees, decoderVolees(texte))
        assertEquals(38, volees[0].total)
    }

    @Test
    fun flechesConnuesDeduitesDesVolees() {
        val s = Seance(dateJour = 0, distanceM = 18, cibleCm = 40, score = 83, flechesParVolee = 6,
            volees = "X,10,9,8,M,1;T45")
        assertEquals(12, s.flechesConnues())
        assertNull(Seance(dateJour = 0, distanceM = 18, cibleCm = 40, score = 200).flechesConnues())
    }

    @Test
    fun statistiques() {
        val a = Seance(id = 1, dateJour = 10, distanceM = 18, cibleCm = 40, score = 50, volees = "10,10,10,10,10;M,M,M,M,M", flechesParVolee = 5)
        val b = Seance(id = 2, dateJour = 11, distanceM = 18, cibleCm = 40, score = 90, nbFleches = 10)
        val c = Seance(id = 3, dateJour = 12, distanceM = 18, cibleCm = 40, score = 300) // flèches inconnues
        val st = calculerStats(listOf(c, b, a))
        assertEquals(3, st.nbSeances)
        assertEquals(20, st.nbFleches)
        assertEquals(7.0, st.moyenneParFleche!!, 1e-9)
        assertEquals(300, st.meilleureSeance!!.score)
        assertEquals(50, st.meilleureVolee)
        assertEquals(5, st.repartition["10"])
        assertEquals(5, st.repartition["M"])
        assertEquals(listOf(10L, 11L), st.progression.map { it.jour })
    }
}

class MoyennesTest {
    @Test
    fun moyennesParVoleeEtSeance() {
        val s = Seance(dateJour = 0, distanceM = 18, cibleCm = 40, score = 83, flechesParVolee = 6,
            volees = "X,10,9,8,M,1;T45")
        val vs = decoderVolees(s.volees)
        assertEquals(2, s.nbVolees())
        assertEquals(38.0 / 6, vs[0].moyenne(6)!!, 1e-9)
        assertEquals(7.5, vs[1].moyenne(6)!!, 1e-9)
        assertEquals(83.0 / 12, s.moyenneParFleche()!!, 1e-9)
        // Score total sans nombre de flèches : pas de moyenne.
        assertNull(Seance(dateJour = 0, distanceM = 18, cibleCm = 40, score = 200).moyenneParFleche())
        assertEquals(0, Seance(dateJour = 0, distanceM = 18, cibleCm = 40, score = 200).nbVolees())
    }
}

class TropheesTest {
    private fun seance(id: Long, jour: Long, volees: String, distance: Int = 18) = Seance(
        id = id, dateJour = jour, distanceM = distance, cibleCm = 40, flechesParVolee = 3,
        volees = volees, score = decoderVolees(volees).sumOf { it.total },
        nbFleches = decoderVolees(volees).sumOf { it.fleches?.size ?: 3 },
    )

    private fun ids(s: Seance, avant: List<Seance> = emptyList()) = tropheesDeSeance(s, avant).map { it.first.id }.toSet()

    @Test
    fun voleesColorees() {
        // Une volée ne reçoit que son meilleur trophée de couleur.
        val s = seance(1, 1, "X,10,9;8,7,9;10,10,X;X,X,X;6,5,M;5,6,5")
        val t = tropheesDeSeance(s, emptyList()).associate { it.first.id to it.second }
        assertEquals(1, t["volee_jaune"])      // X,10,9
        assertEquals(1, t["volee_rouge"])      // 8,7,9
        assertEquals(1, t["volee_parfaite"])   // 10,10,X
        assertEquals(1, t["volee_mouche"])     // X,X,X
        assertEquals(1, t["volee_bleue"])      // 5,6,5
        assertNull(t["volee_blanche"])
        assertNull(t["seance_sans_rate"])      // un M dans la 5e volée
    }

    @Test
    fun seanceUnSeulTropheeDeCouleur() {
        val t = ids(seance(1, 1, "X,10,9;9,9,10"))
        assert("seance_or" in t)
        assert("seance_rouge" !in t)
        assert("seance_sans_rate" !in t)
        assert("seance_sans_rate" in ids(seance(2, 1, "5,5,5;6,6,1")))
        // Une volée saisie en total seul : pas de trophée « sans raté » (détail inconnu).
        assert("seance_sans_rate" !in ids(seance(3, 1, "X,10,9;T27")))
    }

    @Test
    fun moyenne9RemplaceMoyenne8() {
        val t = ids(seance(1, 1, "9,9,9;9,9,9;9,9,9;9,9,9"))
        assert("seance_moy9" in t)
        assert("seance_moy8" !in t)
    }

    @Test
    fun recordEtCarriere() {
        val a = seance(1, 1, "5,5,5;5,5,5")
        val b = seance(2, 2, "8,8,8;8,8,8")
        assert("seance_record" in ids(b, listOf(a)))
        assert("seance_record" !in ids(a))
        assertEquals(2, plusLongueSerie(listOf(a, b)))
        val etats = calculerTrophees(listOf(a, b)).associateBy { it.trophee.id }
        assertEquals(12, etats["fleches_100"]!!.valeur)
        assertEquals(false, etats["fleches_100"]!!.obtenu)
        val nouveaux = nouveauxTrophees(listOf(a), listOf(a, b)).map { it.id }
        assert("seance_record" in nouveaux)
        assert("serie_3" !in nouveaux)
    }

    @Test
    fun dateObtentionCarriere() {
        val ss = (1..10).map { seance(it.toLong(), it * 2L, "1,1,1") } // jours non consécutifs
        val e = calculerTrophees(ss).first { it.trophee.id == "seances_10" }
        assertEquals(20L, e.premiereFois)
    }
}
