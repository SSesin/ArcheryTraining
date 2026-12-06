package fr.tirarc.app.cloud

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import fr.tirarc.app.data.Seance
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.tasks.await

data class Profil(val uid: String, val pseudo: String, val codeAmi: String, val amis: List<String>)

/**
 * Tout ce qui passe par internet (Firebase) : connexion Google, sauvegarde des séances, amis.
 *
 * Organisation des données en ligne :
 *  - users/{uid}            : pseudo, codeAmi, amis (liste d'uid)
 *  - users/{uid}/seances/{uuid} : la séance, visible par ses amis (sans les notes)
 *  - users/{uid}/notes/{uuid}   : les notes de la séance, visibles par soi seul
 *  - codes/{codeAmi}        : uid du propriétaire du code, pour ajouter un ami
 */
object Cloud {
    private val _utilisateur = MutableStateFlow<FirebaseUser?>(null)
    val utilisateur: StateFlow<FirebaseUser?> = _utilisateur

    /** Faux tant que le fichier google-services.json n'a pas été ajouté au projet. */
    var disponible = false
        private set

    fun initialiser(context: Context) {
        disponible = FirebaseApp.getApps(context).isNotEmpty()
        if (!disponible) return
        FirebaseAuth.getInstance().addAuthStateListener { _utilisateur.value = it.currentUser }
    }

    private val db get() = FirebaseFirestore.getInstance()
    private fun uid() = FirebaseAuth.getInstance().currentUser?.uid

    // ---------- Connexion ----------

    /** Ouvre la fenêtre de choix du compte Google. [activite] doit être l'écran affiché. */
    suspend fun connecter(activite: Context) {
        val idClient = activite.resources.getIdentifier("default_web_client_id", "string", activite.packageName)
        check(idClient != 0) { "Firebase n'est pas encore configuré." }
        val option = GetSignInWithGoogleOption.Builder(activite.getString(idClient)).build()
        val requete = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val reponse = CredentialManager.create(activite).getCredential(activite, requete)
        val cred = reponse.credential
        check(cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Compte non reconnu."
        }
        val jeton = GoogleIdTokenCredential.createFrom(cred.data).idToken
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(jeton, null)).await()
        creerProfilSiBesoin()
    }

    fun deconnecter() = FirebaseAuth.getInstance().signOut()

    private suspend fun creerProfilSiBesoin() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val ref = db.collection("users").document(user.uid)
        if (ref.get().await().exists()) return
        val code = genererCodeLibre()
        db.collection("codes").document(code).set(mapOf("uid" to user.uid)).await()
        ref.set(
            mapOf(
                "pseudo" to (user.displayName?.split(" ")?.firstOrNull() ?: "Archer"),
                "codeAmi" to code,
                "amis" to emptyList<String>(),
            ),
        ).await()
    }

    private suspend fun genererCodeLibre(): String {
        val lettres = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // sans I, O, 0, 1 pour éviter les confusions
        repeat(10) {
            val code = (1..6).map { lettres.random() }.joinToString("")
            if (!db.collection("codes").document(code).get().await().exists()) return code
        }
        error("Impossible de créer un code ami, réessayez.")
    }

    // ---------- Profil et amis ----------

    suspend fun profil(uid: String): Profil? {
        val d = db.collection("users").document(uid).get().await()
        if (!d.exists()) return null
        @Suppress("UNCHECKED_CAST")
        return Profil(
            uid = uid,
            pseudo = d.getString("pseudo") ?: "Archer",
            codeAmi = d.getString("codeAmi") ?: "",
            amis = (d.get("amis") as? List<String>) ?: emptyList(),
        )
    }

    suspend fun monProfil(): Profil? = uid()?.let { profil(it) }

    suspend fun changerPseudo(pseudo: String) {
        val u = uid() ?: return
        db.collection("users").document(u).update("pseudo", pseudo.trim().take(30)).await()
    }

    /** Ajoute un ami à partir de son code. L'amitié est réciproque. Renvoie son pseudo. */
    suspend fun ajouterAmi(code: String): String {
        val moi = uid() ?: error("Connectez-vous d'abord.")
        val doc = db.collection("codes").document(code.trim().uppercase()).get().await()
        val ami = doc.getString("uid") ?: error("Code inconnu.")
        check(ami != moi) { "C'est votre propre code." }
        db.collection("users").document(moi).update("amis", FieldValue.arrayUnion(ami)).await()
        db.collection("users").document(ami).update("amis", FieldValue.arrayUnion(moi)).await()
        return profil(ami)?.pseudo ?: "Archer"
    }

    suspend fun retirerAmi(ami: String) {
        val moi = uid() ?: return
        db.collection("users").document(moi).update("amis", FieldValue.arrayRemove(ami)).await()
        db.collection("users").document(ami).update("amis", FieldValue.arrayRemove(moi)).await()
    }

    // ---------- Séances ----------

    private fun versDoc(s: Seance) = mapOf(
        "dateJour" to s.dateJour,
        "distanceM" to s.distanceM,
        "cibleCm" to s.cibleCm,
        "score" to s.score,
        "nbFleches" to s.nbFleches,
        "flechesParVolee" to s.flechesParVolee,
        "volees" to s.volees,
    )

    private fun depuisDoc(uuid: String, d: Map<String, Any?>, notes: String = "") = Seance(
        dateJour = (d["dateJour"] as? Number)?.toLong() ?: 0,
        distanceM = (d["distanceM"] as? Number)?.toInt() ?: 0,
        cibleCm = (d["cibleCm"] as? Number)?.toInt() ?: 0,
        score = (d["score"] as? Number)?.toInt() ?: 0,
        nbFleches = (d["nbFleches"] as? Number)?.toInt(),
        flechesParVolee = (d["flechesParVolee"] as? Number)?.toInt() ?: 6,
        volees = d["volees"] as? String ?: "",
        notes = notes,
        uuid = uuid,
    )

    suspend fun envoyerSeance(s: Seance) {
        val u = uid() ?: return
        val user = db.collection("users").document(u)
        user.collection("seances").document(s.uuid).set(versDoc(s)).await()
        user.collection("notes").document(s.uuid).set(mapOf("notes" to s.notes), SetOptions.merge()).await()
    }

    suspend fun supprimerSeance(uuid: String) {
        val u = uid() ?: return
        val user = db.collection("users").document(u)
        user.collection("seances").document(uuid).delete().await()
        user.collection("notes").document(uuid).delete().await()
    }

    /** Mes séances en ligne (avec leurs notes), pour les restaurer sur un nouveau téléphone. */
    suspend fun mesSeances(): List<Seance> {
        val u = uid() ?: return emptyList()
        val user = db.collection("users").document(u)
        val notes = user.collection("notes").get().await().documents.associate { it.id to (it.getString("notes") ?: "") }
        return user.collection("seances").get().await().documents.map { depuisDoc(it.id, it.data ?: emptyMap(), notes[it.id] ?: "") }
    }

    /** Séances d'un ami à partir d'une date (jours depuis 1970). */
    suspend fun seancesDe(uid: String, depuisJour: Long): List<Seance> =
        db.collection("users").document(uid).collection("seances")
            .whereGreaterThanOrEqualTo("dateJour", depuisJour)
            .get().await().documents.map { depuisDoc(it.id, it.data ?: emptyMap()) }
}
