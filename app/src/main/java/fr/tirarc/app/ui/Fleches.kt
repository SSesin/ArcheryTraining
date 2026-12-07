package fr.tirarc.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.tirarc.app.data.VALEURS_FLECHE
import fr.tirarc.app.data.Volee
import fr.tirarc.app.data.formatMoyenne
import fr.tirarc.app.data.moyenne

/** Couleurs des zones d'un blason : or, rouge, bleu, noir, blanc ; gris pour une flèche manquée. */
fun couleurFleche(v: String): Pair<Color, Color> = when (v) {
    "X", "10", "9" -> Color(0xFFFFD54F) to Color.Black
    "8", "7" -> Color(0xFFE53935) to Color.White
    "6", "5" -> Color(0xFF1E88E5) to Color.White
    "4", "3" -> Color(0xFF212121) to Color.White
    "2", "1" -> Color.White to Color.Black
    else -> Color(0xFF9E9E9E) to Color.White
}

@Composable
fun PastilleFleche(v: String, taille: Dp = 28.dp, onClick: (() -> Unit)? = null) {
    val (fond, texte) = couleurFleche(v)
    Surface(
        shape = CircleShape,
        color = fond,
        border = BorderStroke(1.dp, Color(0xFF757575)),
        modifier = Modifier.size(taille).let { if (onClick != null) it.clickable(onClick = onClick) else it },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                v,
                color = texte,
                fontWeight = FontWeight.Bold,
                fontSize = (taille.value * 0.4f).sp,
            )
        }
    }
}

/** Ligne récapitulative d'une volée déjà saisie. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LigneVolee(numero: Int, v: Volee, flechesParVolee: Int, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("V$numero", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
            Box(Modifier.weight(1f)) {
                if (v.fleches != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        v.fleches.forEach { PastilleFleche(it) }
                    }
                } else {
                    Text("Total saisi directement", style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(v.total.toString(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                v.moyenne(flechesParVolee)?.let {
                    Text("moy. ${formatMoyenne(it)}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Pavé de saisie d'une volée : on touche la valeur de chaque flèche, ou on tape le total.
 * La volée est ajoutée automatiquement quand toutes ses flèches sont saisies.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaisieVolee(numero: Int, flechesParVolee: Int, onAjout: (Volee) -> Unit) {
    var encours by rememberSaveable { mutableStateOf(listOf<String>()) }
    var total by rememberSaveable { mutableStateOf("") }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Volée $numero", style = MaterialTheme.typography.titleMedium)

            // Flèches déjà touchées pour cette volée.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(flechesParVolee) { i ->
                    val f = encours.getOrNull(i)
                    if (f != null) PastilleFleche(f, 32.dp)
                    else Box(
                        Modifier.size(32.dp).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VALEURS_FLECHE.forEach { v ->
                    PastilleFleche(v, 48.dp) {
                        val nouvelle = encours + v
                        if (nouvelle.size >= flechesParVolee) {
                            onAjout(Volee.detaillee(nouvelle))
                            encours = emptyList()
                        } else {
                            encours = nouvelle
                        }
                    }
                }
            }

            if (encours.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { encours = encours.dropLast(1) }) { Text("Effacer la dernière") }
                    Button(onClick = { onAjout(Volee.detaillee(encours)); encours = emptyList() }) {
                        Text("Valider (${encours.size} fl.)")
                    }
                }
            } else {
                Text("ou", style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChampNombre(total, { total = it.take(3) }, "Total de la volée", Modifier.weight(1f), "pts")
                    Button(
                        onClick = { total.toIntOrNull()?.let { onAjout(Volee.totale(it)) }; total = "" },
                        enabled = total.toIntOrNull() != null,
                    ) { Text("Ajouter") }
                }
            }
        }
    }
}
