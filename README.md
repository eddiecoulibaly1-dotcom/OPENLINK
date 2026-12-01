# OPENLINK RF Mobile

Application Android open-source d'analyse, d'optimisation et de gestion intelligente de la connectivité Internet mobile, sans équipement externe.

## Réalité technique et sécurité
OPENLINK ne crée pas d'Internet et ne convertit pas les ondes radio ambiantes en accès Internet. Il optimise et diagnostique les accès existants et autorisés. Aucun contournement de protection, accès réseau non autorisé, interception ou décryptage.

## Prototype
Le prototype local P2.2-H comprend:
- diagnostics ConnectivityManager / NetworkCapabilities et tests HTTPS
- découverte Wi-Fi soumise aux restrictions Android et consentement
- suggestions Wi-Fi système, jamais connexion forcée
- optimisation data, cache local, historique opt-in
- downloader HTTPS limité, budget de données, DNS/IP strict, reprise HTTP
- modèle de politique WorkManager / UIDT (Android 14+) encore non connecté aux APIs UIDT réelles

## État de validation (2026-12-01)
233 vérifications isolées/statique/stubs annoncées dans le rapport local. Build Android réel, APK, tests téléphone et transfert HTTPS réel restent **non validés**. CI Android est configurée, mais aucun résultat CI ne doit être considéré réussi avant exécution.

## Build
JDK 17, Android SDK Platform 35, Gradle 8.9:
```sh
gradle testDebugUnitTest assembleDebug
./scripts/verify_source.sh
```

## Roadmap
- P0: importer et vérifier le code complet; CI Android
- P0.1: APK debug reproductible et validation téléphone
- P0.2: test réseau autorisé, portail captif, Data Saver, roaming, metered
- P2.2-H: connecter UIDT/WorkManager aux APIs Android après tests
- P3: optimisation local-first et cache/téléchargements consentis

Voir `docs/` pour recherche, journal et backlog.
