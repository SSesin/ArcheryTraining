package fr.tirarc.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.tirarc.app.data.Seance
import fr.tirarc.app.data.Stats
import fr.tirarc.app.data.VALEURS_FLECHE
import fr.tirarc.app.data.calculerStats
import fr.tirarc.app.data.formatMoyenne
import fr.tirarc.app.data.moyenneParFleche
import fr.tirarc.app.data.nbVolees
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

private const val MS_JOUR = 86_400_000L

enum class Periode(val label: String) {
    SEMAINE("7 jours"), MOIS("30 jours"), TRIMESTRE("3 mois"), ANNEE("Cette année"), TOUT("Tout"), PERSO("Choisir…")
}

private fun f1(d: Double) = String.format(Locale.FRENCH, "%.1f", d)
private fun f2(d: Double) = String.format(Locale.FRENCH, "%.2f", d)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(vm: AppViewModel, onOuvrir: (Long) -> Unit, onTrophees: () -> Unit) {
    val toutes by vm.seances.collectAsState()
    var periode by rememberSaveable { mutableStateOf(Periode.MOIS) }
    var debutPerso by rememberSaveable { mutableStateOf(LocalDate.now().minusDays(30).toEpochDay()) }
    var finPerso by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var choixDates by rememberSaveable { mutableStateOf(false) }
    var distance by rememberSaveable { mutableStateOf<Int?>(null) }

    val aujourdhui = LocalDate.now()
    val (debut, fin) = when (periode) {
        Periode.SEMAINE -> aujourdhui.minusDays(6).toEpochDay() to aujourdhui.toEpochDay()
        Periode.MOIS -> aujourdhui.minusDays(29).toEpochDay() to aujourdhui.toEpochDay()
        Periode.TRIMESTRE -> aujourdhui.minusMonths(3).toEpochDay() to aujourdhui.toEpochDay()
        Periode.ANNEE -> aujourdhui.withDayOfYear(1).toEpochDay() to aujourdhui.toEpochDay()
        Periode.TOUT -> Long.MIN_VALUE to Long.MAX_VALUE
        Periode.PERSO -> debutPerso to finPerso
    }
    val dansPeriode = toutes.filter { it.dateJour in debut..fin }
    val distances = dansPeriode.map { it.distanceM }.distinct().sorted()
    val seances = dansPeriode.filter { distance == null || it.distanceM == distance }
    val stats = calculerStats(seances)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Statistiques") },
                actions = { TextButton(onClick = onTrophees) { Text("🏆 Trophées") } },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Filtres : période puis distance, sur une seule ligne chacun.
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Periode.entries) { p ->
                        FilterChip(
                            selected = periode == p,
                            onClick = { periode = p; if (p == Periode.PERSO) choixDates = true },
                            label = { Text(p.label) },
                        )
                    }
                }
            }
            if (periode == Periode.PERSO) {
                item {
                    Text(
                        "Du ${formatDate(debutPerso)} au ${formatDate(finPerso)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { choixDates = true },
                    )
                }
            }
            if (distances.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(selected = distance == null, onClick = { distance = null }, label = { Text("Toutes distances") }) }
                        items(distances) { d ->
                            FilterChip(selected = distance == d, onClick = { distance = d }, label = { Text("$d m") })
                        }
                    }
                }
            }

            if (seances.isEmpty()) {
                item {
                    Text(
                        "Aucun entraînement sur cette période.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(top = 32.dp),
                    )
                }
                return@LazyColumn
            }

            item { Chiffres(stats) }
            if (stats.progression.size >= 2) item { Progression(stats) }
            if (stats.repartition.values.any { it > 0 }) item { Repartition(stats.repartition) }

            item { Text("Entraînements de la période", style = MaterialTheme.typography.titleMedium) }
            items(seances, key = { it.id }) { s -> LigneSeance(s) { onOuvrir(s.id) } }
        }
    }

    if (choixDates) {
        val etat = rememberDateRangePickerState(
            initialSelectedStartDateMillis = debutPerso * MS_JOUR,
            initialSelectedEndDateMillis = finPerso * MS_JOUR,
        )
        DatePickerDialog(
            onDismissRequest = { choixDates = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        etat.selectedStartDateMillis?.let { debutPerso = it / MS_JOUR }
                        finPerso = (etat.selectedEndDateMillis ?: etat.selectedStartDateMillis)?.div(MS_JOUR) ?: finPerso
                        choixDates = false
                    },
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { choixDates = false }) { Text("Annuler") } },
        ) {
            DateRangePicker(etat, modifier = Modifier.weight(1f), title = { Text("Période", Modifier.padding(16.dp)) })
        }
    }
}

@Composable
private fun Chiffres(s: Stats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Chiffre("Séances", s.nbSeances.toString(), Modifier.weight(1f))
                Chiffre("Flèches", if (s.nbFleches > 0) s.nbFleches.toString() else "—", Modifier.weight(1f))
                Chiffre("Moy. / flèche", s.moyenneParFleche?.let { f2(it) } ?: "—", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth()) {
                Chiffre("Meilleur score", s.meilleureSeance?.score?.toString() ?: "—", Modifier.weight(1f))
                Chiffre("Moy. / séance", s.moyenneParSeance?.let { f1(it) } ?: "—", Modifier.weight(1f))
                Chiffre("Meilleure volée", s.meilleureVolee?.toString() ?: "—", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Chiffre(label: String, valeur: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valeur, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Courbe de la moyenne par flèche, séance après séance. Toucher un point affiche sa valeur. */
@Composable
private fun Progression(s: Stats) {
    val pts = s.progression
    var choisi by rememberSaveable { mutableStateOf(pts.lastIndex) }
    if (choisi > pts.lastIndex) choisi = pts.lastIndex
    val couleur = MaterialTheme.colorScheme.primary
    val grille = MaterialTheme.colorScheme.outlineVariant
    val anneau = MaterialTheme.colorScheme.surface
    val min = pts.minOf { it.moyenneParFleche }
    val max = pts.maxOf { it.moyenneParFleche }
    val bas = (min - 0.5).coerceAtLeast(0.0)
    val haut = (max + 0.5).coerceAtMost(10.0)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Progression : moyenne par flèche", style = MaterialTheme.typography.titleMedium)
            val p = pts[choisi]
            Text(
                "${formatDate(p.jour)} : ${f2(p.moyenneParFleche)} pts / flèche",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row {
                Column(Modifier.height(160.dp).padding(end = 6.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Text(f1(haut), style = MaterialTheme.typography.labelSmall)
                    Text(f1(bas), style = MaterialTheme.typography.labelSmall)
                }
                Canvas(
                    Modifier.weight(1f).height(160.dp).pointerInput(pts) {
                        detectTapGestures { pos ->
                            val pas = if (pts.size > 1) size.width.toFloat() / (pts.size - 1) else 0f
                            choisi = pts.indices.minByOrNull { abs(it * pas - pos.x) } ?: choisi
                        }
                    },
                ) {
                    val pas = if (pts.size > 1) size.width / (pts.size - 1) else 0f
                    fun y(v: Double) = (size.height * (1 - (v - bas) / (haut - bas).coerceAtLeast(0.1))).toFloat()
                    drawLine(grille, Offset(0f, 0f), Offset(size.width, 0f), 1f)
                    drawLine(grille, Offset(0f, size.height), Offset(size.width, size.height), 1f)
                    val positions = pts.mapIndexed { i, pt -> Offset(i * pas, y(pt.moyenneParFleche)) }
                    positions.zipWithNext { a, b -> drawLine(couleur, a, b, 2.dp.toPx()) }
                    val o = positions[choisi]
                    drawLine(grille, Offset(o.x, 0f), Offset(o.x, size.height), 1f)
                    positions.forEachIndexed { i, pos ->
                        val r = if (i == choisi) 6.dp.toPx() else 4.dp.toPx()
                        drawCircle(anneau, r + 2.dp.toPx(), pos)
                        drawCircle(couleur, r, pos)
                    }
                }
            }
        }
    }
}

/** Nombre de flèches par zone, avec la couleur de la zone du blason. */
@Composable
private fun Repartition(rep: Map<String, Int>) {
    val total = rep.values.sum().coerceAtLeast(1)
    val maxi = rep.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Répartition des flèches", style = MaterialTheme.typography.titleMedium)
            Text("Volées saisies flèche par flèche", style = MaterialTheme.typography.bodySmall)
            VALEURS_FLECHE.forEach { v ->
                val n = rep[v] ?: 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PastilleFleche(v, 24.dp)
                    Box(Modifier.weight(1f).height(16.dp).padding(horizontal = 8.dp)) {
                        if (n > 0) {
                            Box(
                                Modifier.fillMaxHeight().fillMaxWidth(n.toFloat() / maxi)
                                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                                    .background(couleurFleche(v).first),
                            )
                        }
                    }
                    Text(
                        "$n  (${(n * 100 / total)} %)",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(80.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LigneSeance(s: Seance, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(formatDate(s.dateJour), style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(
                        "${s.distanceM} m · cible ${s.cibleCm} cm",
                        s.nbVolees().takeIf { it > 0 }?.let { "$it volées" },
                        s.moyenneParFleche()?.let { "moy. ${formatMoyenne(it)}" },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(s.score.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
