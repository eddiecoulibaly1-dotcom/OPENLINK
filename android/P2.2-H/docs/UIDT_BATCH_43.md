# Batch 43 — sécurisation du magasin de reprise HTTPS

Date : 2026-12-02 UTC  
Branche : `import/full-p2-2-h`  
Version staging : `0.5.0-alpha.20` (versionCode 24)

## Changement

`DownloadResumeStore` refuse désormais les chemins de parent non canoniques/symboliques et n'ouvre les fichiers de partie, de métadonnées ou temporaires qu'avec `NOFOLLOW_LINKS`. Les fichiers doivent être réguliers, les tailles de partie sont relues après le parsing des métadonnées, et l'écriture temporaire est protégée contre les liens symboliques avant le remplacement atomique. Le repli non atomique ne s'applique qu'à `AtomicMoveNotSupportedException`, pas à toute erreur.

`clear()` ne suit jamais un lien symbolique : il supprime au plus le lien lui-même dans un parent vérifié, jamais sa cible externe.

## Tests

- Runner autonome Kotlin/JVM : **12/12 PASS**.
- Cas ajoutés : lien symbolique sur le fichier partiel, sur les métadonnées, sur le fichier temporaire et sur le parent.
- Les quatre cas vérifient que la cible extérieure reste intacte.
- Le runner est ajouté à `run_all_model_tests.sh`; le vérificateur source exige le runner, son script et les garde-fous `NOFOLLOW_LINKS`.

## Limites

- Ces tests JVM/Linux ne remplacent pas la CI Android, JUnit Gradle ni un essai sur téléphone.
- Le moteur ne reprend toujours qu'avec un strong ETag identique et une réponse HTTP 206 conforme. Aucun contournement proxy, réseau privé ou portail captif.
- L'archive ProxySafe exacte (113 fichiers, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`) reste à réconcilier.

## Validation finale CI et APK

- Android Run 75 [46914430613](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46914430613) : **SUCCESS** sur le commit `a3e93889502264a836abc69014986eb4ed17b7d7`. JDK 17, Android SDK 35 / Build Tools 35.0.0, Gradle 8.9, vérificateur source, `testDebugUnitTest`, `assembleDebug`, SHA-256 et upload réussis. Gradle : **BUILD SUCCESSFUL en 2 min 9 s**.
- Model Run 92 [46914430632](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46914430632) : **SUCCESS**. Le runner combiné et les étapes de stores persistants/adaptateur HTTP réussissent ; `DownloadResumeStoreTestRunner: 12/12 PASS`, y compris dans la suite combinée et dans la validation séparée du magasin.
- Version construite : `0.5.0-alpha.20`, versionCode 24, minSdk 29, compileSdk 35.
- Artefact GitHub ID `15624942052`, nom `OPENLINK-P2.2-H-debug-apk`, taille ZIP 3 315 105 octets, SHA-256 ZIP `ff251659fc5b1186369d065d58d2ec33f1c120fbd92ec1666c3acbdc9ec7b090`, expiration `2026-12-16T15:28:15Z`.
- APK extrait : **9 362 232 octets**, SHA-256 `8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca`. Le checksum interne correspond ; l'archive de livraison et l'archive ZIP APK passent `unzip -t`.
- Copies vérifiées : `/mnt/data/OPENLINK_RF_Mobile_0.5.0-alpha.20_Run75.apk` et sidecar SHA-256.

## Limites et état restant

- Aucun appareil Android ni ADB n'est disponible : aucune installation physique, validation Android 14/16 réelle, test opérateur ou test de Task Manager Stop n'est revendiqué.
- L'inventaire récursif de la bibliothèque contient 63 ZIP. Le seul candidat P2.2-H est l'archive de 110 fichiers, SHA-256 `d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049`; elle ne correspond pas à l'archive ProxySafe attendue de 113 fichiers, SHA-256 `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`. Aucun import intégral n'est revendiqué.
- `main` reste `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`. La branche de staging n'est ni fusionnée ni promue ; PR #2, #4 et #5 restent ouvertes/brouillon/non fusionnées.
- Avertissement non bloquant observé : le SDK Manager CLI `sdkmanager` est déprécié. Aucun échec de build.


