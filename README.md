# Tir à l'arc

Application Android pour suivre ses entraînements de tir à l'arc et retrouver rapidement les réglages de son arc pour chaque distance.

## Fonctions

- **Entraînements** : date, distance de tir, taille de la cible, score, nombre de flèches (facultatif) et notes. Filtre par distance, meilleur score et moyenne.
- **Réglages de l'arc** : une fiche par distance (hauteur et dérive du viseur, notes).
- Quand vous saisissez un entraînement, le réglage enregistré pour la distance choisie s'affiche automatiquement.
- Tout est stocké sur le téléphone : pas de compte, pas besoin d'internet.

## Installer l'application sur votre téléphone

1. Sur votre téléphone, ouvrez la page **Releases** de ce dépôt (colonne de droite sur GitHub) et choisissez la plus récente.
2. Téléchargez le fichier `TirArc.apk`.
3. Ouvrez-le. Android vous demandera d'autoriser l'installation d'applications depuis votre navigateur : acceptez.

À chaque modification du code, GitHub construit automatiquement une nouvelle version (onglet **Actions**). Installer la nouvelle version par-dessus l'ancienne conserve vos données.

## Pour les développeurs

Kotlin, Jetpack Compose (Material 3), Room pour la base locale. Ouvrir le dossier dans Android Studio, ou `./gradlew assembleDebug`.
