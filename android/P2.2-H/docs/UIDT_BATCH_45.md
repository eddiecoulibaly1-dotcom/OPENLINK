# Batch 45 — distinguer les motifs d'arrêt UIDT et WorkManager

Date : 2026-12-02 UTC

## Constat

Le chemin d'affichage UIDT de `MainActivity.refreshWorkStatus()` transmettait `JobParameters.getStopReason()` à `WorkStopReasonFormatter`, alors que ce formateur est conçu pour `WorkInfo.stopReason`.

Les deux API n'ont pas le même espace de constantes :
- `JobParameters.STOP_REASON_UNDEFINED` vaut 0 depuis API 31.
- `JobParameters.STOP_REASON_TIMEOUT_ABANDONED` vaut 16 depuis API 36 (Android 16).
- WorkManager possède des sentinelles propres, notamment `STOP_REASON_FOREGROUND_SERVICE_TIMEOUT = -128`, `STOP_REASON_NOT_STOPPED = -256` et `STOP_REASON_UNKNOWN = -512`.

Le diagnostic UIDT pouvait donc afficher un code non reconnu ou une explication inadaptée. Les motifs sont des informations de diagnostic uniquement ; ils ne commandent jamais une reprise ni un contournement de quota.

## Correction

- Ajout de `JobSchedulerStopReasonFormatter.kt`, distinct de `WorkStopReasonFormatter.kt`.
- Le chemin UIDT utilise désormais `JobSchedulerStopReasonFormatter.label(Build.VERSION.SDK_INT, stopReason)`.
- Le chemin WorkManager conserve `WorkStopReasonFormatter.label(stopReason)`.
- API < 31 : le motif est indiqué comme indisponible.
- API 31–35 : codes JobScheduler publics 0–15 reconnus ; code 16 reste explicitement inconnu.
- API 36+ : code 16 est libellé « délai dépassé ; JobParameters possiblement abandonné ou référence perdue », sans affirmer que l'abandon est certain.
- Les codes inconnus et les sentinelles négatives WorkManager restent visibles comme non reconnus côté JobScheduler.
- Le motif 13 rappelle qu'il ne prouve pas un arrêt UIDT depuis Task Manager : Android peut tuer le processus sans appeler `onStopJob()`.

## Fichiers ajoutés / modifiés

- `app/src/main/java/com/openlinkrf/mobile/JobSchedulerStopReasonFormatter.kt`
- `app/src/test/java/com/openlinkrf/mobile/JobSchedulerStopReasonFormatterTest.kt`
- `scripts/JobSchedulerStopReasonFormatterTestRunner.kt`
- `scripts/run_job_scheduler_stop_reason_tests.sh`
- `MainActivity.kt` : formatage UIDT dédié.
- `scripts/run_all_model_tests.sh` : runner ajouté à la suite combinée.
- `scripts/verify_source.sh` : présence des sources/tests et séparation des deux formateurs exigées.

## Vérifications locales

- Runner Kotlin/JVM : **22/22 PASS** avec Kotlin 1.9.0 / JDK 21.
- Compilation syntaxique des trois tests JUnit contre stubs JUnit : PASS (ce n'est pas une exécution JUnit Gradle).
- `bash -n run_job_scheduler_stop_reason_tests.sh` : PASS.
- Read-back GitHub : les sources, le test, le runner, le script, `MainActivity.kt`, `run_all_model_tests.sh` et `verify_source.sh` ont été relus ; les appels UIDT et WorkManager utilisent chacun leur formateur.
- APK alpha.20 local re-vérifié : 9 362 232 octets, SHA-256 `8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca`, ZIP valide.

## CI et livraison

- Dernier commit applicatif : `d2795cf0c45341e7c0314652b95f2d627a7c368d`.
- Dernier commit de test : `d2365cf46ca9b2345287fc4d465a1ee7a43d671a`.
- La recherche GitHub des runs push pour le commit final retourne une liste vide ; le statut combiné ne contient aucun contexte. Aucun Android Gradle/JUnit CI ni APK alpha.21 n'est revendiqué.
- Le connecteur GitHub disponible n'expose pas d'action `workflow_dispatch`; ses commits de contenu ne déclenchent pas les workflows observés dans ce dépôt.
- Version staging reste `0.5.0-alpha.21`, versionCode 25 ; compilation à confirmer.
- Dernier APK effectivement construit/vérifié : alpha.20, artefact `15624942052`, SHA-256 ci-dessus.

## État du dépôt

- Branche : `import/full-p2-2-h`.
- Comparaison vérifiée : 335 commits en avance et 2 en retard sur `main`.
- `main` reste à `f20f7f3a2fbcee7e21fd0b302c34547e372a8669`.
- PR #2, #4, #5 ouvertes et non fusionnées ; PR #6 fermée sans fusion.
- Issue #3 ouverte et actualisée par commentaire.
- Aucun changement de production, signature, secrets, release ou `main`.

## Blocages persistants

- Archive ProxySafe originale : 113 fichiers, 432 419 octets, SHA-256 attendu `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`. Non retrouvée et non importée intégralement. Le candidat 110 fichiers forçant `Proxy.NO_PROXY` reste exclu.
- Pas de téléphone Android ni ADB : tests physiques Android 14/16 non revendiqués.

## Références officielles

- JobParameters / stop reasons : https://developer.android.com/reference/android/app/job/JobParameters
- UIDT lifecycle et Task Manager Stop : https://developer.android.com/develop/background-work/background-tasks/uidt
- WorkInfo stop reasons : https://developer.android.com/reference/androidx/work/WorkInfo
- AndroidX WorkInfo source / sentinelles : https://android.googlesource.com/platform/frameworks/support/+/0895cb80b1f67ad0d5b4818196b903ff17c203fd/work/work-runtime/src/main/java/androidx/work/WorkInfo.kt

## Prochaine étape

1. Obtenir une exécution CI autorisée sur le commit staging courant ; valider `verify_source.sh`, `testDebugUnitTest` et `assembleDebug`.
2. Vérifier le nouvel APK et son SHA-256 seulement après succès CI.
3. Conserver les motifs d'arrêt comme diagnostics, sans logique de reprise automatique.
4. Poursuivre la réconciliation de l'archive ProxySafe et organiser les essais physiques Android 14/16.
