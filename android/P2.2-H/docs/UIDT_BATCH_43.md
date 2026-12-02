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

## Validation en attente

Android Gradle, JUnit, assembleDebug, artefact et checksum doivent être confirmés par les workflows déclenchés par ce commit. Aucun test matériel n'est revendiqué.

