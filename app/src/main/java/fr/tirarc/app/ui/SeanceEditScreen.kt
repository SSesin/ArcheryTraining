package fr.tirarc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.tirarc.app.data.Reglage
import fr.tirarc.app.data.Seance
import fr.tirarc.app.data.Volee
import fr.tirarc.app.data.decoderVolees
import fr.tirarc.app.data.encoderVolees
import fr.tirarc.app.data.formatMoyenne
import fr.tirarc.app.data.nouveauxTrophees
import fr.tirarc.app.data.tropheesDeSeance
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.FilterChip
import java.time.LocalDate
import java.util.UUID

private const val MS_PAR_JOUR = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeanceEditScreen(vm: AppViewModel, id: Long, onFini: () -> Unit) {
    val nouveau = id == 0L
    var charge by rememberSaveable { mutableStateOf(nouveau) }
    var jour by rememberSaveable { mutableStateOf(LocalDate.now().toEpochDay()) }
    var distance by rememberSaveable { mutableStateOf("") }
    var cible by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableStateOf("") }
    var fleches by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var choixDate by rememberSaveable { mutableStateOf(false) }
    var confirmerSuppr by rememberSaveable { mutableStateOf(false) }
    var existante by rememberSaveable { mutableStateOf(false) }
    var modeVolees by rememberSaveable { mutableStateOf(true) }
    var voleesTxt by rememberSaveable { mutableStateOf("") }
    var parVolee by rememberSaveable { mutableStateOf("6") }
    var voleeASupprimer by rememberSaveable { mutableStateOf(-1) }
    var uuid by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var nouveaux by rememberSaveable { mutableStateOf(listOf<String>()) }
    val toutesSeances by vm.seances.collectAsState()
    val volees = decoderVolees(voleesTxt)
    val nbParVolee = parVolee.toIntOrNull()?.takeIf { it > 0 } ?: 6

    LaunchedEffect(id) {
        if (!nouveau && !charge) {
            vm.seance(id)?.let { s ->
                jour = s.dateJour
                distance = s.distanceM.toString()
                cible = s.cibleCm.toString()
                score = s.score.toString()
                fleches = s.nbFleches?.toString() ?: ""
                notes = s.notes
                voleesTxt = s.volees
                uuid = s.uuid
                parVolee = s.flechesParVolee.toString()
                modeVolees = s.volees.isNotBlank()
                existante = true
            }
            charge = true
        }
    }

    // Réglage enregistré pour la distance saisie, affiché comme rappel.
    val distanceInt = distance.toIntOrNull()
    val reglage by produceState<Reglage?>(null, distanceInt) {
        value = distanceInt?.let { vm.reglage(it) }
    }

    val valide = distance.toIntOrNull() != null && cible.toIntOrNull() != null &&
        (if (modeVolees) volees.isNotEmpty() else score.toIntOrNull() != null)

    fun construire() = Seance(
        id = if (nouveau) 0 else id,
        dateJour = jour,
        distanceM = distance.toInt(),
        cibleCm = cible.toInt(),
        score = if (modeVolees) volees.sumOf { it.total } else score.toInt(),
        nbFleches = if (modeVolees) volees.sumOf { it.fleches?.size ?: nbParVolee } else fleches.toIntOrNull(),
        notes = notes.trim(),
        flechesParVolee = nbParVolee,
        volees = if (modeVolees) voleesTxt else "",
        uuid = uuid,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (nouveau) "Nouvel entraînement" else "Entraînement") },
                navigationIcon = {
                    IconButton(onClick = onFini) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                },
                actions = {
                    if (existante) {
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
            OutlinedButton(onClick = { choixDate = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.DateRange, null)
                Text("  " + formatDate(jour))
            }

            Text("Distance de tir", style = MaterialTheme.typography.titleSmall)
            ChoixRapide(DISTANCES_COURANTES, distance, "m") { distance = it.toString() }
            ChampNombre(distance, { distance = it }, "Distance", Modifier.fillMaxWidth(), "m")

            reglage?.let { r -> RappelReglage(r) }

            Text("Taille de la cible", style = MaterialTheme.typography.titleSmall)
            ChoixRapide(CIBLES_COURANTES, cible, "cm") { cible = it.toString() }
            ChampNombre(cible, { cible = it }, "Cible", Modifier.fillMaxWidth(), "cm")

            Text("Score", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = modeVolees, onClick = { modeVolees = true }, label = { Text("Par volée") })
                FilterChip(selected = !modeVolees, onClick = { modeVolees = false }, label = { Text("Score total seulement") })
            }
            if (modeVolees) {
                ChoixRapide(listOf(3, 6), parVolee, "flèches par volée") { parVolee = it.toString() }
                volees.forEachIndexed { i, v -> LigneVolee(i + 1, v, nbParVolee) { voleeASupprimer = i } }
                SaisieVolee(volees.size + 1, nbParVolee) { v -> voleesTxt = encoderVolees(volees + v) }
                if (volees.isNotEmpty()) {
                    val nbFl = volees.sumOf { it.fleches?.size ?: nbParVolee }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Total : ${volees.sumOf { it.total }} pts · ${volees.size} volées · $nbFl flèches" +
                                (if (nbFl > 0) "\nMoyenne par flèche : ${formatMoyenne(volees.sumOf { it.total }.toDouble() / nbFl)}" else ""),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ChampNombre(score, { score = it }, "Score", Modifier.weight(1f), "pts")
                    ChampNombre(fleches, { fleches = it }, "Flèches (facultatif)", Modifier.weight(1f))
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (météo, sensations…)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            // Trophées gagnés par cette séance (volées et séance).
            if (valide) {
                val courante = construire()
                val avant = toutesSeances.filter {
                    it.uuid != uuid && (it.dateJour < courante.dateJour || (it.dateJour == courante.dateJour && it.id < courante.id))
                }
                val gagnes = tropheesDeSeance(courante, avant)
                if (gagnes.isNotEmpty()) {
                    Text("Trophées de cette séance", style = MaterialTheme.typography.titleSmall)
                    gagnes.forEach { (t, n) ->
                        Text(
                            "${t.icone}  ${t.nom}" + if (n > 1) "  ×$n" else "",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val s = construire()
                    val gagnes = nouveauxTrophees(toutesSeances, toutesSeances.filter { it.uuid != uuid } + s)
                    vm.enregistrerSeance(s)
                    if (gagnes.isEmpty()) onFini()
                    else nouveaux = gagnes.map { "${it.icone}  ${it.nom}\n${it.description}" }
                },
                enabled = valide,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Enregistrer") }
        }
    }

    if (choixDate) {
        val etat = rememberDatePickerState(initialSelectedDateMillis = jour * MS_PAR_JOUR)
        DatePickerDialog(
            onDismissRequest = { choixDate = false },
            confirmButton = {
                TextButton(onClick = {
                    etat.selectedDateMillis?.let { jour = it / MS_PAR_JOUR }
                    choixDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { choixDate = false }) { Text("Annuler") } },
        ) { DatePicker(etat) }
    }

    if (nouveaux.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { nouveaux = emptyList(); onFini() },
            title = { Text("🎉 Nouveau trophée !") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    nouveaux.forEach { Text(it) }
                }
            },
            confirmButton = { TextButton(onClick = { nouveaux = emptyList(); onFini() }) { Text("Super !") } },
        )
    }

    if (voleeASupprimer >= 0) {
        AlertDialog(
            onDismissRequest = { voleeASupprimer = -1 },
            title = { Text("Supprimer la volée ${voleeASupprimer + 1} ?") },
            confirmButton = {
                TextButton(onClick = {
                    voleesTxt = encoderVolees(volees.filterIndexed { i, _ -> i != voleeASupprimer })
                    voleeASupprimer = -1
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { voleeASupprimer = -1 }) { Text("Annuler") } },
        )
    }

    if (confirmerSuppr) {
        AlertDialog(
            onDismissRequest = { confirmerSuppr = false },
            title = { Text("Supprimer cet entraînement ?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.supprimerSeance(construireOuVide(id, jour).copy(uuid = uuid))
                    confirmerSuppr = false
                    onFini()
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { confirmerSuppr = false }) { Text("Annuler") } },
        )
    }
}

/** Room supprime par clé primaire : seul l'identifiant compte. */
private fun construireOuVide(id: Long, jour: Long) = Seance(id = id, dateJour = jour, distanceM = 0, cibleCm = 0, score = 0)

@Composable
fun RappelReglage(r: Reglage) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Votre réglage à ${r.distanceM} m", style = MaterialTheme.typography.labelLarge)
            Text(
                listOfNotNull(
                    r.hauteurViseur.takeIf { it.isNotBlank() }?.let { "Hauteur : $it" },
                    r.deriveViseur.takeIf { it.isNotBlank() }?.let { "Dérive : $it" },
                ).joinToString("   ").ifEmpty { "—" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (r.notes.isNotBlank()) Text(r.notes, style = MaterialTheme.typography.bodySmall)
        }
    }
}
