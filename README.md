# NIICE_CLEANNER — Android 2.0

Application Android native, légère et hors ligne. Elle diffuse de courtes séquences audio contrôlées destinées à aider à déplacer de petites gouttes d'eau ou des particules libres présentes au niveau de la grille du haut-parleur.

## Améliorations 2.0
- Interface sombre « glass / neon » dessinée avec les composants Android natifs.
- Orbite audio animée avec Canvas, sans bibliothèque graphique externe ni ressources lourdes.
- Trois programmes courts : balayage progressif (30 s), impulsions douces (20 s), balayage lent (20 s).
- Génération PCM en temps réel via `AudioTrack`, phase continue, fondu d'entrée/sortie et écriture partielle gérée.
- Arrêt automatique, arrêt lors du passage en arrière-plan et nettoyage du cycle de vie audio.
- Niveau numérique volontairement modéré ; le volume système Android reste prioritaire.
- Aucun accès Internet, permission microphone ou collecte de données.
- Compatibilité déclarée à partir d'Android 6.0 (API 23), sous réserve des capacités audio de l'appareil.

## Compilation
- Android Studio récent
- JDK 17
- Android SDK 35
- Ouvrir le dossier racine `NIICE_CLEANNER`, synchroniser Gradle puis choisir **Build > Build APK(s)**.
- APK debug attendu : `app/build/outputs/apk/debug/app-debug.apk`.

La première synchronisation Gradle peut nécessiter Internet pour télécharger le plugin Android Gradle et les composants SDK. Une fois les dépendances installées et mises en cache, l'application elle-même fonctionne hors ligne.

## Limites et sécurité
- Un signal audio ne peut pas aspirer la poussière, retirer des dépôts incrustés, réparer un haut-parleur ni garantir l'expulsion de l'eau. Les résultats dépendent du téléphone, de la grille et de la présence d'obstructions.
- Le programme cible la sortie haut-parleur ; il ne nettoie pas le microphone par émission sonore. Pour le micro, utiliser une brosse souple, sèche et propre, sans pousser les saletés dans l'ouverture.
- Ne pas augmenter le volume au maximum dans l'espoir d'améliorer le résultat. Arrêter en cas de grésillement, vibration inhabituelle ou échauffement. Ne pas utiliser près de l'oreille.
- Après immersion ou en cas de dysfonctionnement persistant, faire sécher et contrôler l'appareil selon les recommandations du fabricant.

## Publication GitHub
Publier les sources, pas les clés de signature privées. Tester sur plusieurs appareils physiques avant toute publication Play Store.

## Version 2.1 — interface Liquid Glass
- Fond ambiant animé dessiné sur Canvas (aucune image ni bibliothèque externe).
- Panneaux translucides simulés, contours lumineux, coins arrondis et élévation douce.
- Apparition progressive des sections et retour tactile animé sur les boutons.
- Orbite audio enrichie avec anneaux et points lumineux, cadence réduite pour limiter la charge.
- Interface Android native Java : le projet n'utilise pas de CSS/HTML. Les effets Liquid Glass sont réalisés avec `GradientDrawable`, `Canvas` et les animations Android natives.

Les animations sont décoratives et ne mesurent pas réellement le son. La compatibilité et la fluidité doivent être validées sur plusieurs appareils physiques. Aucun traitement audio ne garantit le retrait de poussière ou d'eau.
