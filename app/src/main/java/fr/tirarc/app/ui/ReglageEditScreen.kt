package fr.tirarc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.tirarc.app.data.Reglage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReglageEditScreen(vm: AppViewModel, distance: Int, onFini: () -> Unit) {
    val nouveau = distance < 0
    var charge by rememberSaveable { mutableStateOf(nouveau) }
    var dist by rememberSaveable { mutableStateOf("") }
    var hauteur by rememberSaveable { mutableStateOf("") }
    var derive by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var confirmerSuppr by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(distance) {
        if (!nouveau && !charge) {
            vm.reglage(distance)?.let { r ->
                dist = r.distanceM.toString()
                hauteur = r.hauteurViseur
                derive = r.deriveViseur
                notes = r.notes
            }
            charge = true
        }
    }

    val reglages by vm.reglages.collectAsState()
    val distInt = dist.toIntOrNull()
    // Avertit si une autre fiche existe déjà pour cette distance (elle serait remplacée).
    val doublon = distInt != null && distInt != distance && reglages.any { it.distanceM == distInt }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (nouveau) "Nouvelle distance" else "Réglage à $distance m") },
                navigationIcon = {
                    IconButton(onClick = onFini) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                },
                actions = {
                    if (!nouveau) {
                        IconButton(onClick = { confirmerSuppr = true }) { Icon(Icons.Filled.Delete, "Supprimer") }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Distance", style = MaterialTheme.typography.titleSmall)
            ChoixRapide(DISTANCES_COURANTES, dist, "m") { dist = it.toString() }
            ChampNombre(dist, { dist = it }, "Distance", Modifier.fillMaxWidth(), "m")
            if (doublon) {
                Text(
                    "Une fiche existe déjà pour $distInt m : elle sera remplacée.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            OutlinedTextField(
                value = hauteur,
                onValueChange = { hauteur = it },
                label = { Text("Hauteur du viseur") },
                placeholder = { Text("ex. 5,2 ou 3 tours") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = derive,
                onValueChange = { derive = it },
                label = { Text("Dérive (gauche / droite)") },
                placeholder = { Text("ex. 2 clics à gauche") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (puissance, flèches, repose-flèche…)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    vm.enregistrerReglage(
                        Reglage(distInt!!, hauteur.trim(), derive.trim(), notes.trim()),
                        ancienneDistance = if (nouveau) null else distance,
                    )
                    onFini()
                },
                enabled = distInt != null && distInt > 0,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Enregistrer") }
        }
    }

    if (confirmerSuppr) {
        AlertDialog(
            onDismissRequest = { confirmerSuppr = false },
            title = { Text("Supprimer le réglage à $distance m ?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.supprimerReglage(Reglage(distance))
                    confirmerSuppr = false
                    onFini()
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { confirmerSuppr = false }) { Text("Annuler") } },
        )
    }
}
