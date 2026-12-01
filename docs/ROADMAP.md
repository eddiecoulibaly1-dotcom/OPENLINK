# Roadmap — OPENLINK RF Mobile

Date de révision: 1 décembre 2026

## P0 — Reproductibilité / release gate
- [ ] Importer le prototype complet depuis l'archive de travail.
- [ ] Android Gradle build + tests JUnit dans GitHub Actions.
- [ ] Générer APK debug; vérifier artifact et SHA.
- [ ] Installer sur Android réel et valider permissions, diagnostics et suggestions Wi-Fi.
- [ ] Audit privacy/security et accessibilité.

## P1 — Connectivité autorisée
- [x] Diagnostics NetworkCapabilities et validation Internet.
- [x] Scan Wi-Fi avec permissions et limites documentées.
- [x] Suggestions Wi-Fi soumises au système.
- [ ] Validation terrain de services Wi-Fi locaux; couverture, accès et coût vérifiés individuellement.
- [ ] Test portail captif, réseau mesuré, Data Saver, roaming et bascule Android.

## P2 — Efficacité data
- [x] Cache local-first avec TTL/LRU et limites.
- [x] Politique Wi-Fi-only / réseau mesuré / Data Saver / batterie / stockage.
- [x] Téléchargements HTTPS bornés et DNS strict.
- [x] Budget payload quotidien local et gestionnaire de fichiers.
- [x] Reprise HTTP persistante avec ETag fort, Range et If-Range.
- [x] Modèle de choix WorkManager/UIDT (12 tests; intégration UIDT non faite).
- [ ] Serveur de test autorisé + tests HTTPS et interruption/reprise en réel.
- [ ] UIDT Android 14+ uniquement pour transferts longs réellement user-initiated, après tests notification/cancel/resume.

## P3 — Options
- [ ] VoIP app-to-app entre comptes et appareils autorisés, avec test réel.
- [ ] Passpoint/OpenRoaming: disponibilité et autorisation locales confirmées avant recommandation.
- [ ] Étude d'autres APIs de connectivité sans promesse de multi-network.
