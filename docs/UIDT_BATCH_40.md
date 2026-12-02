# Batch 40 — nettoyage borné et sûr des verrous de destination

Date : 2026-12-02 UTC
Branche : import/full-p2-2-h
Version visée : 0.5.0-alpha.17 (versionCode 21)

## Implémentation

- Nouveau DestinationLockRegistry.kt : un verrou de registre permanent .openlink-locks/.registry.lck sérialise l'ouverture/acquisition des verrous par destination avec les opérations de nettoyage.
- DownloadDestinationLock.tryAcquire acquiert le verrou de registre uniquement pendant l'ouverture et l'acquisition du verrou SHA-256 par destination ; le verrou de registre est immédiatement relâché après acquisition. Le verrou par destination reste détenu pendant tout le bail.
- Le ramasse-miettes ne traite que les noms SHA-256 [0-9a-f]{64}.lck, refuse les liens symboliques et les fichiers non réguliers, et ne supprime un fichier qu'après avoir acquis son verrou exclusif sous le même verrou de registre.
- Le fichier permanent .registry.lck n'est jamais supprimé. Les verrous actifs sont conservés ; une contention du verrou de registre reporte simplement le nettoyage.
- Le travail est borné : au plus 32 entrées visitées et 16 suppressions par réservation cache. Les passes suivantes poursuivent le nettoyage.
- DownloadCacheCoordinator.tryReserve exécute cette maintenance bornée avant la réservation. Une erreur d'intégrité ou de chemin provoque un refus explicite ; une simple contention reporte la maintenance.
- Les scripts de tests modèles, Worker, HTTP épinglé et moteur de téléchargement incluent désormais le nouveau composant. Le script de test du moteur de téléchargement a aussi été ramené à une seule commande kotlinc correcte.

## Validation locale

- Compilation Kotlin/JVM du helper, du vrai DownloadDestinationLock.kt modifié et du runner dédié : PASS.
- DownloadDestinationLockGcTestRunner : 6/6 PASS.
- Les scénarios couvrent la contention du verrou global entre processus, la réentrance, le nettoyage des fichiers orphelins, la conservation d'un verrou actif dans le même processus, la conservation d'un verrou détenu par un processus enfant, la récupération après destruction forcée, le traitement borné et le refus des liens symboliques.
- Compilation et exécution locales sur JVM/Linux ; cela ne remplace pas un build Android Gradle ni un essai sur téléphone.

## Limites

- Le verrou permanent .registry.lck est volontairement conservé ; le nettoyage vise uniquement les verrous SHA-256 par destination.
- Le nettoyage se déclenche à l'occasion d'une réservation cache, pas par un service périodique.
- Les verrous du registre de réservations cache sous filesDir/openlink_cache_reservations/locks restent gérés par le ledger et ne sont pas touchés par ce nettoyeur.
- Aucun appareil Android/ADB n'est disponible : aucune validation Android 14/16 physique n'est revendiquée.
- L'archive ProxySafe originale (113 fichiers, SHA-256 87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a) reste à réconcilier. Le candidat de 110 fichiers, au transport ancien Proxy.NO_PROXY, demeure exclu.
- Aucun changement de main, production, secrets, signature, configuration release ou état de fusion des PR.

## Références officielles

- Android FileChannel.tryLock : https://developer.android.com/reference/java/nio/channels/FileChannel
- Android UIDT : https://developer.android.com/develop/background-work/background-tasks/uidt
- Android 16 — changements de comportement : https://developer.android.com/about/versions/16/behavior-changes-all

## CI

État au moment de ce commit : workflows Android et modèle déclenchés/à confirmer. Aucun APK alpha.17 n'est annoncé avant vérification des runs, de l'artefact et de son SHA-256.
