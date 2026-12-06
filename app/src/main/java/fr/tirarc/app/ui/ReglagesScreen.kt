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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.tirarc.app.data.Reglage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReglagesScreen(vm: AppViewModel, onOuvrir: (Int) -> Unit) {
    val reglages by vm.reglages.collectAsState()
    Scaffold(
        topBar = { TopAppBar(title = { Text("Réglages de l'arc") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOuvrir(-1) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nouvelle distance") },
            )
        },
    ) { padding ->
        if (reglages.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Aucun réglage enregistré.\nAjoutez une fiche par distance pour retrouver vos réglages de viseur en un coup d'œil.",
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
            items(reglages, key = { it.distanceM }) { r -> CarteReglage(r) { onOuvrir(r.distanceM) } }
        }
    }
}

@Composable
private fun CarteReglage(r: Reglage, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${r.distanceM} m",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(96.dp),
            )
            Column(Modifier.weight(1f)) {
                Text("Hauteur : ${r.hauteurViseur.ifBlank { "—" }}", style = MaterialTheme.typography.titleMedium)
                Text("Dérive : ${r.deriveViseur.ifBlank { "—" }}", style = MaterialTheme.typography.titleMedium)
                if (r.notes.isNotBlank()) {
                    Text(r.notes, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
        }
    }
}
