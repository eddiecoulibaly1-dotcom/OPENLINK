# Batch 41 — observabilité des motifs d'arrêt WorkManager et UIDT

Date : 2026-12-02 UTC
Branche : import/full-p2-2-h
Version visée : 0.5.0-alpha.18 (versionCode 22)

## Vérification de l'état antérieur

- Branche import avant Batch 41 : b1ae04f3504835f874a75d6aac9f7a9cde954b3b.
- main reste f20f7f3a2fbcee7e21fd0b302c34547e372a8669.
- Arbre import non tronqué : 224 entrées, 169 blobs, 123 blobs sous android/P2.2-H/.
- PR #2, #4 et #5 sont ouvertes, brouillon et non fusionnées ; Issue #3 est ouverte.
- Le commit applicatif Batch 40 fee1037b573f9a0f34bf9b03aabcab3af3e3f415 a été construit après le rapport initial : Android Run 64 (46882831550) SUCCESS et Model Run 81 (46882831474) SUCCESS.
- Artefact alpha.17 : ID 15603628536, ZIP SHA-256 8f6aa4b2227752024ee329c8b3dd7fa924bd940ca6cf5d2337058d3d0fc7ff90. APK 9 341 164 octets, SHA-256 0665121d5d8d0d6676c9c1c042a8e1f8d24a79eddc1c93b39dcea07c2e1ba4da. ZIP externe, checksum interne et intégrité ZIP PASS.

## Implémentation Batch 41

- Nouveau WorkStopReasonFormatter.kt : libellés français pour les constantes publiques WorkInfo de motif d'arrêt, y compris quota, connectivité, batterie, stockage, timeout, préemption, restrictions arrière-plan, standby, arrêt utilisateur, traitement système, estimation de lancement et inconnu.
- MainActivity affiche le motif UIDT déjà enregistré et son libellé. Pour WorkManager, elle lit WorkInfo.stopReason uniquement à partir d'Android 12/API 31, puis affiche la raison de la tentative précédente. Les valeurs proviennent de WorkManager/JobScheduler, pas d'une inférence OPENLINK.
- UidtDownloadScheduler.writeStatus conserve les écritures asynchrones pour la progression fréquente ; les états terminaux et les motifs d'arrêt utilisent commit() afin de terminer l'écriture avant le retour de onStopJob().
- Ajout d'un test JUnit couvrant toutes les constantes et les codes inconnus, d'un runner autonome et d'un stub des constantes WorkInfo pour la suite modèles.
- Version staging portée à 0.5.0-alpha.18, versionCode 22.

## Validation locale

- Kotlin/JVM 1.9.0, JDK 21 : WorkStopReasonFormatterTestRunner: 19/19 PASS.
- Le runner utilise un stub limité aux constantes publiques WorkInfo ; il ne remplace ni le test JUnit Android ni assembleDebug.

## Limites et exactitude

- WorkManager conserve WorkInfo.stopReason dans son propre état de travail ; l'API getStopReason() est disponible sur Android 12/API 31+ et indique le motif de la tentative précédente.
- Pour UIDT, le code est enregistré quand onStopJob() est appelé. Android peut tuer immédiatement le processus lorsque l'utilisateur arrête un job depuis Task Manager sans appeler onStopJob(). Dans ce cas, aucun code applicatif ne peut garantir l'écriture du motif ; la reprise reste manuelle à partir de l'état partiel persistant.
- Android 10/11 ne fournit pas le getter WorkInfo stop reason ; l'interface n'affiche donc pas de motif détaillé WorkManager sur ces versions.
- Aucun test téléphone/ADB, aucun changement de main, aucune fusion, aucune modification de signature, secrets ou configuration release.
- Archive ProxySafe originale 113 fichiers toujours non réconciliée ; le candidat 110 fichiers avec Proxy.NO_PROXY reste exclu.

## Références officielles

- Android UIDT : https://developer.android.com/develop/background-work/background-tasks/uidt
- WorkInfo.stopReason et constantes : https://developer.android.com/reference/androidx/work/WorkInfo
- ListenableWorker.getStopReason : https://developer.android.com/reference/androidx/work/ListenableWorker


## Validation CI finale — alpha.18

- Commit applicatif : 100c3bce7acd179208515cf400e32468de787a5a.
- Android Run 65 [46896331832](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46896331832) : SUCCESS. Source verifier PASS ; JDK 17 ; Android SDK 35 / Build Tools 35.0.0 ; Gradle 8.9 ; testDebugUnitTest PASS ; assembleDebug PASS ; SHA-256 et upload PASS. BUILD SUCCESSFUL, 40 tâches (39 exécutées, 1 à jour).
- Model Run 82 [46896331330](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/actions/runs/46896331330) : SUCCESS. 332 assertions/tests de modèles et adaptateurs, dont WorkStopReasonFormatterTestRunner 19/19 ; compilation Worker/OkHttp contre stubs PASS.
- Artefact GitHub : 15612381068, nom OPENLINK-P2.2-H-debug-apk, ZIP 3 307 612 octets, SHA-256 ed99bfa56250c6408bbd46b59b4b4c70d2a75e779bf096cd364691edc618dfa4, expiration 2026-12-16T13:55:15Z.
- APK extrait : 9 343 436 octets, SHA-256 91ee39b6acf9d40e12c73b8aac6427c684ab4d57b6df9fd2349ca05614b54c88. Le checksum contenu dans l'artefact correspond ; l'archive de livraison et l'archive APK passent le test ZIP.
- Version compilée : 0.5.0-alpha.18, versionCode 22.
- Avertissements non bloquants : l'outil sdkmanager CLI est annoncé déprécié par Android ; Notification.Builder.addAction(int, CharSequence, PendingIntent) est déprécié. Aucun échec associé.
- Pas d'installation sur téléphone/ADB disponible : la validation matérielle reste ouverte.
