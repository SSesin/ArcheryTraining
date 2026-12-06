package fr.tirarc.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val DISTANCES_COURANTES = listOf(18, 20, 25, 30, 40, 50, 60, 70, 90)
val CIBLES_COURANTES = listOf(40, 60, 80, 122)

private val FORMAT_DATE = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.FRENCH)
fun formatDate(jour: Long): String = LocalDate.ofEpochDay(jour).format(FORMAT_DATE)
    .replaceFirstChar { it.uppercase() }

/** Champ texte qui n'accepte que des chiffres. */
@Composable
fun ChampNombre(
    valeur: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffixe: String? = null,
) {
    OutlinedTextField(
        value = valeur,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(5)) },
        label = { Text(label) },
        suffix = suffixe?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

/** Rangée de boutons pour choisir rapidement une valeur courante. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoixRapide(valeurs: List<Int>, actuelle: String, unite: String, onChoix: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        valeurs.forEach { v ->
            FilterChip(
                selected = actuelle == v.toString(),
                onClick = { onChoix(v) },
                label = { Text("$v $unite") },
            )
        }
    }
}
