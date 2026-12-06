package fr.tirarc.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.tirarc.app.data.AppDatabase
import fr.tirarc.app.data.Reglage
import fr.tirarc.app.data.Seance
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val seanceDao = db.seanceDao()
    private val reglageDao = db.reglageDao()

    val seances: StateFlow<List<Seance>> = seanceDao.toutes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reglages: StateFlow<List<Reglage>> = reglageDao.tous()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun seance(id: Long): Seance? = seanceDao.parId(id)
    suspend fun reglage(distanceM: Int): Reglage? = reglageDao.pourDistance(distanceM)

    fun enregistrerSeance(s: Seance) = viewModelScope.launch { seanceDao.enregistrer(s) }
    fun supprimerSeance(s: Seance) = viewModelScope.launch { seanceDao.supprimer(s) }

    fun enregistrerReglage(r: Reglage, ancienneDistance: Int?) = viewModelScope.launch {
        // Si la distance a été changée, on retire l'ancienne fiche.
        if (ancienneDistance != null && ancienneDistance != r.distanceM) {
            reglageDao.pourDistance(ancienneDistance)?.let { reglageDao.supprimer(it) }
        }
        reglageDao.enregistrer(r.copy(majLe = System.currentTimeMillis()))
    }
    fun supprimerReglage(r: Reglage) = viewModelScope.launch { reglageDao.supprimer(r) }
}
