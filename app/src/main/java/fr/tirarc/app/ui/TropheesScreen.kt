package fr.tirarc.app.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.tirarc.app.data.EtatTrophee
import fr.tirarc.app.data.Niveau
import fr.tirarc.app.data.calculerTrophees

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TropheesScreen(vm: AppViewModel, onRetour: () -> Unit) {
    val seances by vm.seances.collectAsState()
    val etats = remember(seances) { calculerTrophees(seances) }
    val obtenus = etats.count { it.obtenu }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trophées  $obtenus / ${etats.size}") },
                navigationIcon = {
                    IconButton(onClick = onRetour) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Niveau.entries.forEach { niveau ->
                val liste = etats.filter { it.trophee.niveau == niveau }
                item(key = niveau.name) {
                    Text(
                        niveau.titre,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    if (niveau == Niveau.VOLEE) {
                        Text(
                            "Comptent seulement les volées saisies flèche par flèche (3 flèches minimum).",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                items(liste, key = { it.trophee.id }) { CarteTrophee(it) }
            }
        }
    }
}

@Composable
private fun CarteTrophee(e: EtatTrophee) {
    val t = e.trophee
    Card(
        colors = if (e.obtenu) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        else CardDefaults.cardColors(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                t.icone,
                fontSize = 32.sp,
                modifier = Modifier.width(52.dp).alpha(if (e.obtenu) 1f else 0.3f),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t.nom, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(t.description, style = MaterialTheme.typography.bodySmall)
                when {
                    t.niveau == Niveau.CARRIERE && !e.obtenu -> {
                        LinearProgressIndicator(
                            progress = { (e.valeur.toFloat() / t.objectif).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                        Text("${e.valeur} / ${t.objectif}", style = MaterialTheme.typography.labelSmall)
                    }
                    e.obtenu -> Text(
                        (if (t.niveau != Niveau.CARRIERE) "Obtenu ${e.nbFois} fois · " else "") +
                            "1re fois le ${e.premiereFois?.let { formatDate(it) } ?: "—"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    else -> Text("Pas encore obtenu", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
