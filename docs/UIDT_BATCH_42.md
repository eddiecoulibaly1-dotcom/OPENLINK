# Batch 42 — Historique local des fins de processus Android

Date : 2026-12-02 UTC  
Branche : \`import/full-p2-2-h\`  
Version staging : \`0.5.0-alpha.19\` (\`versionCode 23\`)

## État de référence avant le lot

- HEAD documentaire précédent : \`31a25143e1d5d9a28c101be60574374900c9e76c\`.
- \`main\` reste à \`f20f7f3a2fbcee7e21fd0b302c34547e372a8669\`.
- PR #2, #4 et #5 : ouvertes, en brouillon et non fusionnées.
- Issue #3 : ouverte.
- Le dernier APK confirmé reste alpha.18 (Run 65, artefact 15612381068). Aucun APK alpha.19 n'est revendiqué.

## Implémentation

- Nouveau \`ProcessExitDiagnostics.kt\` : modèle JVM pur pour classer, borner et présenter les raisons d'arrêt.
- Nouveau \`ApplicationExitInfoReader.kt\` : lecture de \`ActivityManager.getHistoricalProcessExitReasons(context.packageName, 0, 5)\`, uniquement à partir d'Android 11 / API 30.
- \`MainActivity\` expose une section locale « Historique des arrêts Android » et un bouton d'actualisation.
- L'historique est limité aux cinq dernières entrées, triées par horodatage décroissant. Les horodatages non positifs sont rejetés.
- Les descriptions fournies par Android sont nettoyées et limitées à 180 caractères.
- Les codes introduits plus tard sont protégés par version : App Freezer à partir d'API 33 ; état du paquet et mise à jour à partir d'API 34.
- Les motifs inconnus restent visibles avec leur code numérique.

## Garde-fous d'interprétation et de confidentialité

- \`REASON_USER_REQUESTED\` est présenté comme un arrêt demandé par l'utilisateur (par exemple force-stop ou retrait des applications récentes). Il ne prouve **pas** un arrêt UIDT depuis Task Manager.
- Les motifs de fin de processus ne sont pas automatiquement corrélés à un échec réseau : ils décrivent la fin du processus, pas la cause d'un transfert particulier.
- Aucun flux ANR/tombstone (\`getTraceInputStream\`) ni résumé d'état du processus n'est lu.
- Aucun PID, trace, télémétrie ou rapport n'est envoyé ; la consultation est locale.
- L'API n'est pas disponible avant Android 11 ; l'interface affiche une explication au lieu d'inventer un diagnostic.

## Tests locaux

- \`ProcessExitDiagnosticsTestRunner\` : **19/19 PASS** avec Kotlin/JVM 1.9.0 et JDK 21.
- Couverture : plafond de cinq entrées, ordre chronologique, horodatages invalides, API minimale, libellés mémoire/crash/ANR, garde-fous API 33/34, codes inconnus et nettoyage des descriptions.
- Six méthodes JUnit ajoutées dans \`ProcessExitDiagnosticsTest.kt\`.
- Le runner autonome compile le modèle pur sans Android SDK.

## CI, APK et limites

- Dernier commit applicatif : \`db35f20ae1b1daae5241d618ff16372fce5115d2\`.
- Le contrôle combiné de ce commit ne renvoie encore aucun statut ; la recherche de runs associée au commit ne retourne aucun run (le wrapper de runs ne remonte que les déclenchements pull-request). **La compilation Android, JUnit Gradle et assembleDebug d'alpha.19 ne sont donc pas confirmés.**
- Les workflows Android et modèles sont configurés sur push vers cette branche et sur \`workflow_dispatch\`, mais aucun run alpha.19 n'est attesté ici.
- Dernier APK effectivement vérifié : alpha.18, Run 65, artefact 15612381068 ; checksum et intégrité ZIP précédemment vérifiés. Aucun essai d'installation physique/ADB.
- Le conteneur dispose de Kotlin/JDK mais pas de Gradle/Android SDK/ADB.

## Import ProxySafe

- Archive attendue : 113 fichiers, 432 419 octets décompressés, SHA-256 \`87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a\`.
- Aucun fichier source correspondant n'a été retrouvé dans la recherche de bibliothèque de ce cycle.
- Le ZIP local \`OPENLINK-P2.2-H-Run-46814583755.zip\` a été inspecté : il contient uniquement \`app-debug.apk\` et son checksum (2 entrées), SHA-256 \`fbb4707d7fc3178346870248c1dcc619ce039238801260e8f0f1d1eae0d65225\`. C'est un artefact APK, pas l'archive source attendue.
- Le candidat antérieur de 110 fichiers avec \`Proxy.NO_PROXY\` reste exclu afin de ne pas écraser la politique de proxy système fail-closed.

## Références Android officielles

- \`ApplicationExitInfo\` : https://developer.android.com/reference/android/app/ApplicationExitInfo
- Diagnostic des OOM historiques : https://developer.android.com/topic/performance/memory/guide/java-memory
- UIDT et arrêt immédiat depuis Task Manager : https://developer.android.com/develop/background-work/background-tasks/uidt
- Quotas Android 16 : https://developer.android.com/about/versions/16/behavior-changes-all

## Prochaines étapes

1. Vérifier l'apparition des deux workflows sur les commits alpha.19 ; ne publier aucun APK avant preuve CI et checksum.
2. Ajouter une corrélation prudente avec les marqueurs de reprise, sans inférer qu'un arrêt de processus a nécessairement interrompu un transfert.
3. Proposer une reprise manuelle seulement lorsque le fichier partiel et le protocole de reprise sont valides.
4. Continuer à rechercher l'archive ProxySafe exacte et à préserver \`main\`.


## Vérifications locales complémentaires (hors CI)

- `ApplicationExitInfoReader.kt` compilé avec le modèle contre des stubs minimaux `ActivityManager` / `ApplicationExitInfo` / `Context` / `Build` : PASS. Ce contrôle vérifie la syntaxe et les propriétés utilisées, pas la compatibilité avec un véritable `android.jar`.
- Le fichier JUnit a été compilé syntaxiquement contre un stub minimal `org.junit` : PASS. Cela ne constitue ni une exécution JUnit ni le test Gradle Android.
- Le runner autonome reste le seul résultat de test comportemental local : 19/19 PASS.
