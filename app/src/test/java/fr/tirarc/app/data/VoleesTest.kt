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
