# Batch 44 — reprise manuelle sûre des téléchargements interrompus

Date : 2026-12-02 UTC  
Branche : \`import/full-p2-2-h\`  
Version staging : \`0.5.0-alpha.21\` (versionCode 25)

## Fonction livrée

- Ajout de \`DownloadRecoveryAdvisor.kt\`, une politique pure et locale qui ne planifie jamais de travail.
- Ajout du bouton « Vérifier une reprise locale » dans \`MainActivity\`.
- L'inspection porte uniquement sur l'URL HTTPS et le plafond saisis par l'utilisateur.
- L'application vérifie l'état des travaux WorkManager pour le nom unique de cette URL et les jobs UIDT correspondants. Si l'état du planificateur ne peut pas être lu, la décision échoue en mode fermé et aucune reprise n'est proposée.
- Le magasin de reprise doit fournir un état valide : URL source identique, ETag fort, taille partielle positive, total supérieur à la partie et inférieur au plafond, URL effective HTTPS sans identifiants, port non standard ni fragment.
- La reprise n'est proposée que si le réseau par défaut est validé, le budget data est suffisant et le verrou de destination peut être acquis.
- Une destination est reverrouillée par le moteur au moment de l'exécution ; le contrôle UI n'est qu'un précontrôle et ne remplace pas le verrou atomique.
- Un transfert déjà actif ou un état de planification inconnu ne donne jamais lieu à un second travail.
- Si un arrêt volontaire explicite est enregistré, l'interface exige une confirmation manuelle fraîche. Aucun démarrage automatique n'est effectué.
- \`ApplicationExitInfo\` reste un contexte de diagnostic du processus. Le code \`REASON_USER_REQUESTED\` ne prouve pas qu'un téléchargement a été annulé ni qu'un UIDT a été arrêté depuis Task Manager.

## Tests

- Runner Kotlin/JVM local : **18/18 PASS** avec dépendances Android/persistance remplacées par des stubs minimaux pour tester la politique pure.
- Huit méthodes JUnit ajoutées dans \`DownloadRecoveryAdvisorTest.kt\`.
- Les scénarios couvrent : état de planification inconnu, transfert actif, absence ou discordance de reprise, ETag faible, downgrade HTTP, taille hors plafond, réseau non validé, budget insuffisant, verrou occupé, annulation explicite et motif ApplicationExitInfo ambigu.
- Compilation syntaxique locale du test JUnit contre stubs : PASS.
- La CI Android Gradle/JUnit/assembleDebug du nouvel alpha.21 doit encore confirmer l'intégration réelle.

## Sécurité et limites

- Aucune reprise automatique au lancement de l'application.
- Aucun réseau privé/local n'est exploré.
- Aucune protection proxy, DNS, portail captif ou opérateur n'est contournée.
- Le client HTTP existant reste responsable de la validation de la réponse HTTP 206, du même ETag fort, des redirections HTTPS, du proxy système et des limites d'octets.
- Le précontrôle du budget peut devenir obsolète entre l'inspection et le clic ; le Worker/UIDT revérifie les réservations et les contraintes avant tout transfert.
- Aucun test physique Android 14/16 ni ADB n'est disponible dans cet environnement.

## Références officielles

- UIDT : https://developer.android.com/develop/background-work/background-tasks/uidt
- ApplicationExitInfo : https://developer.android.com/reference/android/app/ApplicationExitInfo
- WorkManager : https://developer.android.com/develop/background-work/background-tasks/persistent

## État P0

L'archive ProxySafe originale reste à réconcilier : 113 fichiers, 432 419 octets décompressés, SHA-256 attendu \`87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a\`. Le candidat de 110 fichiers et SHA-256 \`d70cdae0f27d786a9ba58a9672afbc78f972529228e11dabcbbb0adbf22f3049\` demeure exclu car il force \`Proxy.NO_PROXY\`.



## Validation CI — état vérifié

- Le commit applicatif qui ajoute l'UI de reprise est \`a2fa123da65349516667ca8afae228b8dacc28f4\`.
- Les commits qui ajoutent le modèle/tests sont \`0a4587f19c04d3cd39efbd0a58bbb234b69299b4\`, \`660fac3b6447bf70fc1d3e327e617a493b9e01db\`, puis \`079b61509ca23bd080e697179d2d55a51aca670e\` (correction de visibilité Kotlin : les types exposant \`ProcessExitRecord\` sont \`internal\`).
- La configuration staging passe à \`0.5.0-alpha.21\`, versionCode 25.
- Les 18 assertions Kotlin/JVM locales passent après la correction de visibilité. La compilation du test JUnit contre des stubs et \`bash -n\` du script dédié passent aussi. Les dépendances Android/persistance de ce runner local sont des stubs ; ce résultat ne remplace pas Gradle/JUnit.
- Le workflow model a été étendu pour accepter les événements \`pull_request\` sur les changements P2.2-H. Un PR temporaire de validation #6 a été ouvert vers la branche staging puis fermé sans fusion ; GitHub n'a déclenché aucun workflow push ni pull_request pour les commits créés par le connecteur. Les statuts combinés sont vides. **Aucune CI Android alpha.21 ni aucun APK alpha.21 n'est revendiqué.**
- PR #6 : https://github.com/eddiecoulibaly1-dotcom/OPENLINK/pull/6 (fermée, non fusionnée, validation seulement).
- Le dernier APK effectivement construit et revérifié reste alpha.20, artefact 15624942052, SHA-256 \`8fc0922d0b98775a0e02c94e01c02ae0356350b9199ceeaea54fc2e6e1703cca\`. Archive APK ZIP valide ; aucun appareil physique/ADB n'est disponible.
