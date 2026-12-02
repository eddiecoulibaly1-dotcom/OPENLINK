# Batch 39 — correction du garde-fou CI et validation alpha.16

Date : 2026-12-02 UTC  
Branche : `import/full-p2-2-h`  
Commit : `8a4102572528c925b7336e8aac31ca8756fb0c2d`

## Cause et correctif

Les Android Runs 60–62 échouaient à l'étape `verify_source.sh`, avant Gradle. Le vérificateur avait été partiellement migré vers la nouvelle signature de `DownloadCacheCoordinator.tryReserve` à cinq arguments (incluant le répertoire durable `filesDir/openlink_cache_reservations`), mais les deux recherches utilisées pour contrôler l'ordre d'acquisition Worker/UIDT recherchaient toujours l'ancienne signature à quatre arguments.

Le correctif aligne les deux motifs `worker_cache_line` et `uidt_cache_line` sur les appels réels à cinq arguments. Le contrôle de l'ordre « verrou destination → réservation cache → moteur de téléchargement » reste actif. Aucun changement du moteur réseau ou des politiques de sécurité n'a été introduit dans ce correctif.

## Validation

- Vérification du fichier relu : blob `0a7452e9299b1da736fdf9cf41902bb500c93620`; les deux motifs mis à jour sont présents.
- Android Run 63 : [46875779828](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46875779828) — **SUCCESS**.
  - JDK 17 ; SDK 35 ; Build Tools 35.0.0 ; Gradle 8.9.
  - Source verifier PASS.
  - `testDebugUnitTest` PASS.
  - `assembleDebug` PASS.
  - SHA-256 et upload PASS.
  - BUILD SUCCESSFUL en 1 min 31 s.
- Model Run 80 : [46875779883](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46875779883) — **SUCCESS**, 324 lignes PASS, 0 FAIL ; compilation Worker et adaptateur HTTP épinglé contre stubs PASS.

## APK alpha.16

- Version : `0.5.0-alpha.16`, versionCode 20, minSdk 29, compileSdk 35.
- Artefact GitHub : `15601355032`.
- Archive ZIP : 3 302 657 octets ; SHA-256 `360fd9d8d47e8727e050f467aad02980b8e17c9c4d2721d6d7e9ad9eb20349a3`.
- APK : 9 328 456 octets ; SHA-256 `6eb3e38247c46fcafd658c8f95c831e0fcd82b7d0b0c3944abbe1d01876a2594`.
- Le SHA-256 du sidecar interne correspond à l'empreinte recalculée ; `unzip -t` passe pour l'archive de livraison et pour l'APK.
- Copie vérifiée dans l'environnement : `/mnt/data/OPENLINK_RF_Mobile_0.5.0-alpha.16_Run63.apk`.
- Expiration de l'artefact GitHub : 2026-12-16 11:56:16 UTC.

## État du dépôt

- HEAD `import/full-p2-2-h` : `8a4102572528c925b7336e8aac31ca8756fb0c2d`.
- Tree récursif : 220 entrées, 165 blobs, 121 blobs sous `android/P2.2-H/`, non tronqué.
- `main` inchangée : `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`.
- Comparaison : 288 commits en avance, 2 en retard.
- PR #2, #4 et #5 restent ouvertes, draft et non fusionnées.

## Limites et sécurité

- Le ZIP ProxySafe exact (113 fichiers, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) reste introuvable. Le candidat 110 fichiers est différent et non importé ; son ancien transport force `Proxy.NO_PROXY`, donc le remplacer ferait régresser la protection proxy système.
- Aucun appareil Android/ADB n'est disponible : aucune installation ou validation physique n'est revendiquée.
- Android 14/16, Task Manager Stop, notifications, roaming, Wi-Fi/cellulaire et portail captif restent à tester sur matériel.
- Avertissement non bloquant : `Notification.Builder.addAction` est déprécié.
- Aucun changement de `main`, aucune fusion, aucun changement de secrets/signature/release et aucun contournement radio/opérateur.

## Recherche officielle et suite

- [UIDT Android](https://developer.android.com/develop/background-work/background-tasks/uidt) : API 34+, tâche initiée par l'utilisateur, fenêtre visible/conditions admises, notification et estimation réseau ; Task Manager Stop peut tuer immédiatement le processus sans appeler `onStopJob()`.
- [Comportements Android 16](https://developer.android.com/about/versions/16/behavior-changes-all) : quotas d'exécution applicables aux jobs ordinaires, y compris WorkManager/JobScheduler/DownloadManager ; journaliser `WorkInfo.getStopReason()` et `JobParameters.getStopReason()`.
- [FileLock API](https://developer.android.com/reference/java/nio/channels/FileLock) : les verrous sont détenus au niveau JVM et ne remplacent pas la synchronisation des threads.

Prochain lot : nettoyage borné et sûr des fichiers de verrouillage orphelins, uniquement sous le verrou global et après vérification qu'aucun verrou actif ne les protège ; puis instrumentation des stop reasons et validation physique.
