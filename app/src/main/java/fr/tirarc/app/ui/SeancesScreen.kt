package fr.tirarc.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.tirarc.app.data.Seance
import fr.tirarc.app.data.calculerStats
import fr.tirarc.app.data.flechesConnues
import fr.tirarc.app.data.formatMoyenne
import fr.tirarc.app.data.moyenneParFleche
import fr.tirarc.app.data.nbVolees
import fr.tirarc.app.data.tropheesDeSeance
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeancesScreen(vm: AppViewModel, onOuvrir: (Long) -> Unit) {
    val seances by vm.seances.collectAsState()
    var filtre by rememberSaveable { mutableStateOf<Int?>(null) }
    val distances = seances.map { it.distanceM }.distinct().sorted()
    val visibles = seances.filter { filtre == null || it.distanceM == filtre }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Mes entraînements") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOuvrir(0L) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nouvel entraînement") },
            )
        },
    ) { padding ->
        if (seances.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Aucun entraînement pour l'instant.\nTouchez « Nouvel entraînement » pour noter votre première séance.",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (distances.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(selected = filtre == null, onClick = { filtre = null }, label = { Text("Toutes") })
                        }
                        items(distances) { d ->
                            FilterChip(selected = filtre == d, onClick = { filtre = d }, label = { Text("$d m") })
                        }
                    }
                }
            }
            item { Resume(visibles) }
            items(visibles, key = { it.id }) { s -> CarteSeance(s) { onOuvrir(s.id) } }
        }
    }
}

@Composable
private fun Resume(seances: List<Seance>) {
    if (seances.isEmpty()) return
    val meilleur = seances.maxOf { it.score }
    val moyenne = seances.map { it.score }.average()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceAround) {
            Stat("Séances", seances.size.toString())
            Stat("Meilleur score", meilleur.toString())
            Stat("Moyenne", String.format(Locale.FRENCH, "%.1f", moyenne))
            // Total des points / total des flèches, sur les séances dont le nombre de flèches est connu.
            calculerStats(seances).moyenneParFleche?.let { Stat("Moy. / flèche", formatMoyenne(it)) }
        }
    }
}

@Composable
private fun Stat(label: String, valeur: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valeur, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CarteSeance(s: Seance, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(formatDate(s.dateJour), style = MaterialTheme.typography.titleMedium)
                Text("${s.distanceM} m · cible ${s.cibleCm} cm", style = MaterialTheme.typography.bodyMedium)
                val details = listOfNotNull(
                    s.nbVolees().takeIf { it > 0 }?.let { "$it volées" },
                    s.flechesConnues()?.let { "$it flèches" },
                    s.moyenneParFleche()?.let { "moy. ${formatMoyenne(it)} / flèche" },
                )
                val nbTrophees = tropheesDeSeance(s, emptyList()).sumOf { it.second }
                if (nbTrophees > 0) {
                    Text("🏆 $nbTrophees trophée" + if (nbTrophees > 1) "s" else "", style = MaterialTheme.typography.labelMedium)
                }
                if (details.isNotEmpty()) {
                    Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                }
                if (s.notes.isNotBlank()) {
                    Text(s.notes, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
            Text(s.score.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}
