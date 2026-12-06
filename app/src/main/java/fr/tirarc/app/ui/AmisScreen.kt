package fr.tirarc.app.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.tirarc.app.cloud.Cloud
import fr.tirarc.app.cloud.Profil
import fr.tirarc.app.data.Seance
import fr.tirarc.app.data.calculerStats
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

private data class Ligne(val profil: Profil, val moi: Boolean, val seances: List<Seance>)

private val PERIODES_AMIS = listOf(Periode.SEMAINE, Periode.MOIS, Periode.TRIMESTRE, Periode.ANNEE, Periode.TOUT)

private fun debutPeriode(p: Periode): Long {
    val a = LocalDate.now()
    return when (p) {
        Periode.SEMAINE -> a.minusDays(6).toEpochDay()
        Periode.MOIS -> a.minusDays(29).toEpochDay()
        Periode.TRIMESTRE -> a.minusMonths(3).toEpochDay()
        Periode.ANNEE -> a.withDayOfYear(1).toEpochDay()
        else -> 0L
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmisScreen(vm: AppViewModel) {
    val utilisateur by Cloud.utilisateur.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var erreur by remember { mutableStateOf<String?>(null) }
    var occupe by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("Amis") }) }) { padding ->
        val mod = Modifier.fillMaxSize().padding(padding).padding(24.dp)
        when {
            !Cloud.disponible -> Column(mod) {
                Text(
                    "La partie en ligne (compte Google et amis) n'est pas encore activée dans cette version de l'application.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            utilisateur == null -> Column(mod, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Comparez vos scores avec vos amis", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Connectez-vous avec votre compte Google : vos séances sont sauvegardées en ligne " +
                        "et vos amis peuvent comparer leurs scores aux vôtres. Vos notes restent privées.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Button(
                    enabled = !occupe,
                    onClick = {
                        scope.launch {
                            occupe = true
                            try {
                                Cloud.connecter(ctx)
                                vm.synchroniser()
                            } catch (e: Exception) {
                                erreur = e.message ?: "Connexion impossible."
                            }
                            occupe = false
                        }
                    },
                ) { Text("Se connecter avec Google") }
                if (occupe) CircularProgressIndicator()
            }
            else -> Connecte(vm, Modifier.fillMaxSize().padding(padding)) { erreur = it }
        }
    }

    erreur?.let { msg ->
        AlertDialog(
            onDismissRequest = { erreur = null },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { erreur = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun Connecte(vm: AppViewModel, modifier: Modifier, onErreur: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val mesSeances by vm.seances.collectAsState()
    var profil by remember { mutableStateOf<Profil?>(null) }
    var amis by remember { mutableStateOf<List<Ligne>>(emptyList()) }
    var chargement by remember { mutableStateOf(true) }
    var rafraichir by remember { mutableIntStateOf(0) }
    var periode by rememberSaveable { mutableStateOf(Periode.MOIS) }
    var distance by rememberSaveable { mutableStateOf<Int?>(null) }
    var code by rememberSaveable { mutableStateOf("") }
    var editionPseudo by remember { mutableStateOf<String?>(null) }
    var amiChoisi by remember { mutableStateOf<Ligne?>(null) }

    LaunchedEffect(Unit) { vm.synchroniser() }
    LaunchedEffect(rafraichir, periode) {
        chargement = true
        try {
            val p = Cloud.monProfil()
            profil = p
            val debut = debutPeriode(periode)
            amis = p?.amis.orEmpty().mapNotNull { uid ->
                Cloud.profil(uid)?.let { Ligne(it, false, Cloud.seancesDe(uid, debut)) }
            }
        } catch (e: Exception) {
            onErreur("Impossible de charger vos amis. Vérifiez votre connexion internet.")
        }
        chargement = false
    }

    val p = profil
    val debut = debutPeriode(periode)
    val moi = p?.let { Ligne(it, true, mesSeances.filter { s -> s.dateJour >= debut }) }
    val toutes = listOfNotNull(moi) + amis
    val distances = toutes.flatMap { l -> l.seances.map { it.distanceM } }.distinct().sorted()
    val classement = toutes
        .map { l -> l to calculerStats(l.seances.filter { distance == null || it.distanceM == distance }) }
        .sortedWith(compareByDescending<Pair<Ligne, fr.tirarc.app.data.Stats>> { it.second.moyenneParFleche ?: -1.0 }
            .thenByDescending { it.second.meilleureSeance?.score ?: -1 })

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Mon profil et mon code ami.
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        p?.pseudo ?: "…",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.clickable { editionPseudo = p?.pseudo ?: "" },
                    )
                    Text("Mon code ami : ${p?.codeAmi ?: "…"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val texte = "Ajoute-moi dans l'app Tir à l'arc avec mon code ami : ${p?.codeAmi}"
                            ctx.startActivity(
                                Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texte),
                                    "Partager mon code",
                                ),
                            )
                        }, enabled = p != null) { Text("Partager") }
                        OutlinedButton(onClick = { editionPseudo = p?.pseudo ?: "" }, enabled = p != null) { Text("Pseudo") }
                        TextButton(onClick = { Cloud.deconnecter() }) { Text("Déconnexion") }
                    }
                }
            }
        }
        // Ajouter un ami.
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                    label = { Text("Code d'un ami") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(enabled = code.length == 6, onClick = {
                    scope.launch {
                        try {
                            val pseudo = Cloud.ajouterAmi(code)
                            code = ""
                            rafraichir++
                            onErreur("$pseudo est maintenant votre ami.")
                        } catch (e: Exception) {
                            onErreur(e.message ?: "Ajout impossible.")
                        }
                    }
                }) { Text("Ajouter") }
            }
        }
        // Filtres.
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PERIODES_AMIS) { pe ->
                    FilterChip(selected = periode == pe, onClick = { periode = pe }, label = { Text(pe.label) })
                }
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
        // Classement.
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.padding(bottom = 6.dp)) {
                        Text("Archer", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        Text("Séances", Modifier.width(60.dp), style = MaterialTheme.typography.labelMedium)
                        Text("Moy./fl.", Modifier.width(60.dp), style = MaterialTheme.typography.labelMedium)
                        Text("Meilleur", Modifier.width(64.dp), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider()
                    if (chargement && amis.isEmpty()) {
                        CircularProgressIndicator(Modifier.padding(16.dp))
                    }
                    classement.forEachIndexed { i, (l, st) ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = !l.moi) { amiChoisi = l }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "${i + 1}. ${l.profil.pseudo}" + if (l.moi) " (moi)" else "",
                                Modifier.weight(1f),
                                fontWeight = if (l.moi) FontWeight.Bold else FontWeight.Normal,
                            )
                            Text(st.nbSeances.toString(), Modifier.width(60.dp))
                            Text(st.moyenneParFleche?.let { String.format(Locale.FRENCH, "%.2f", it) } ?: "—", Modifier.width(60.dp))
                            Text(st.meilleureSeance?.score?.toString() ?: "—", Modifier.width(64.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                    if (amis.isEmpty() && !chargement) {
                        Text(
                            "Ajoutez un ami avec son code pour comparer vos scores.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }

    editionPseudo?.let { valeur ->
        AlertDialog(
            onDismissRequest = { editionPseudo = null },
            title = { Text("Mon pseudo") },
            text = { OutlinedTextField(valeur, { editionPseudo = it.take(30) }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try { Cloud.changerPseudo(valeur); rafraichir++ } catch (e: Exception) { onErreur("Modification impossible.") }
                    }
                    editionPseudo = null
                }, enabled = valeur.isNotBlank()) { Text("Enregistrer") }
            },
            dismissButton = { TextButton(onClick = { editionPseudo = null }) { Text("Annuler") } },
        )
    }

    amiChoisi?.let { l ->
        val seances = l.seances.filter { distance == null || it.distanceM == distance }.sortedByDescending { it.dateJour }
        AlertDialog(
            onDismissRequest = { amiChoisi = null },
            title = { Text(l.profil.pseudo) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (seances.isEmpty()) item { Text("Aucune séance sur cette période.") }
                    items(seances) { s ->
                        Row {
                            Column(Modifier.weight(1f)) {
                                Text(formatDate(s.dateJour), style = MaterialTheme.typography.bodyMedium)
                                Text("${s.distanceM} m · cible ${s.cibleCm} cm", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(s.score.toString(), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { amiChoisi = null }) { Text("Fermer") } },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch {
                        try { Cloud.retirerAmi(l.profil.uid); rafraichir++ } catch (e: Exception) { onErreur("Impossible de retirer cet ami.") }
                    }
                    amiChoisi = null
                }) { Text("Retirer cet ami") }
            },
        )
    }
}
