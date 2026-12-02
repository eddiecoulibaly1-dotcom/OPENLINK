# Batch 46 — diagnostics des jobs UIDT en attente

Date : 2026-12-02 UTC

## Constat

`MainActivity.refreshWorkStatus()` utilisait `UidtDownloadScheduler.isPending()`, qui inspecte `JobScheduler.allPendingJobs`. La documentation Android précise que cette liste inclut les jobs en cours d'exécution ainsi que ceux qui attendent. L'interface pouvait donc afficher « en attente des contraintes » pour un transfert déjà en cours.

## Correction

- Ajout de `JobSchedulerPendingReasonReader`, limité à l'API publique `JobScheduler.getPendingJobReason(jobId)` (API 34+).
- Distinction explicite entre `PENDING`, `EXECUTING`, `MISSING`, `UNAVAILABLE` et `UNSUPPORTED`.
- Les erreurs de permission ou de service échouent en diagnostic indisponible ; elles ne déclenchent aucun repli ni action réseau.
- Ajout de `JobSchedulerPendingReasonFormatter` pour les codes 0–15 et le code 16 API 36 (échéance non atteinte). Les valeurs inconnues restent visibles.
- `PENDING_JOB_REASON_USER` n'est jamais présenté comme preuve d'un arrêt Task Manager UIDT.
- `MainActivity` affiche maintenant « en cours » lorsque JobScheduler retourne `PENDING_JOB_REASON_EXECUTING`, et explique une cause d'attente quand un job est effectivement différé.
- Le texte précise que `getPendingJobReason()` ne retourne qu'une cause lorsque plusieurs contraintes peuvent s'appliquer. Le projet reste compilé avec SDK 35 ; l'API multi-raisons `getPendingJobReasons()` (API 36) n'est pas appelée.

## Tests

- Formatter + reader Kotlin/JVM avec stubs : 35/35 PASS.
- Couverture : 16 motifs connus, gate API 34/36, sentinelles executing/invalid, codes inconnus, absence de service, SecurityException, IllegalArgumentException, état inattendu et API non prise en charge.
- Les tests JUnit du formateur sont ajoutés.
- La compilation Android Gradle/JUnit et l'APK alpha.22 restent à confirmer par GitHub Actions ; aucune validation matérielle n'est revendiquée.

## Version staging

- `0.5.0-alpha.22`
- `versionCode 26`
- minSdk 29, compileSdk 35, JDK 17, Gradle 8.9.

## Sécurité et limites

- Lecture uniquement : aucun job n'est annulé, reprogrammé ou accéléré.
- Aucun motif d'attente ne déclenche une reprise automatique.
- La lecture de `getPendingJobReason()` est une seule raison rapportée par Android, pas une liste exhaustive des contraintes.
- L'API multi-raisons Android 16 n'est pas utilisée car le build reste volontairement sur compileSdk 35.
- Aucun changement de `main`, production, signature, secrets ou release.

## Références officielles

- JobScheduler API : https://developer.android.com/reference/android/app/job/JobScheduler
- UIDT lifecycle : https://developer.android.com/develop/background-work/background-tasks/uidt
