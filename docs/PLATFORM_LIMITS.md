# Android / radio / opérateur — limites

## Android
- Applications tierces n'ont pas le privilège de forcer Wi-Fi on/off ou d'administrer librement les réseaux enregistrés.
- `ConnectivityManager` / `NetworkCallback` observe le réseau; les APIs système décident du réseau par défaut.
- `WifiNetworkSuggestion` / `WifiNetworkSpecifier` sont les approches user/system-mediated pour proposer ou demander une connexion.
- Scan Wi-Fi soumis aux permissions et à la limitation de fréquence; résultats périmés possibles.
- UIDT jobs disponibles API 34+ pour longs transferts initiés par utilisateur, programmés quand l'app est visible, notification obligatoire, estimation payload recommandée; WorkManager reste adapté aux tâches courtes interruptibles.

## Radio et Internet
- L'énergie RF ambiante ne fournit pas de bande passante ni d'autorisation réseau. Récolte RF éventuelle est insuffisante pour alimenter et faire fonctionner un smartphone et ne constitue pas une voie Internet.
- Wi-Fi ouvert ≠ Wi-Fi public autorisé, gratuit, sans portail ou fiable.
- Internet cellulaire dépend d'un service et de la couverture opérateur autorisés.
- Le Wi-Fi peut être mesuré; débit/latence ne sont pas garantis.
- Le multi-network simultané dépend du système, du matériel, des réseaux et de l'app; pas de promesse d'agrégation.

## Références Android
- [Lire l'état du réseau](https://developer.android.com/develop/connectivity/network-ops/reading-network-state)
- [Wi-Fi scanning overview](https://developer.android.com/develop/connectivity/wifi/wifi-scan)
- [Wi-Fi network configuration restrictions](https://developer.android.com/about/versions/10/privacy/changes#configure-wifi)
- [User-initiated data transfer](https://developer.android.com/develop/background-work/background-tasks/uidt)



## Mise à jour de recherche officielle — 2026-12-01

### Android 17 / API 37 — accès réseau local
La documentation Android officielle indique que les protections d'accès LAN deviennent obligatoires pour les applications ciblant Android 17/API 37+: l'accès local est bloqué par défaut et nécessite `ACCESS_LOCAL_NETWORK` runtime lorsqu'il est réellement nécessaire. Pour la découverte système-médiée, privilégier les sélecteurs/pickers qui évitent l'autorisation générale. OPENLINK ne doit pas ajouter de scan LAN, mDNS/SSDP ou socket vers des adresses locales sans besoin explicite, justification et consentement; le diagnostic Internet public HTTPS et les API ConnectivityManager ne doivent pas être confondus avec la découverte locale.

Référence officielle: https://developer.android.com/privacy-and-security/local-network-permission

### Android 16 — WorkManager quotas
Les tâches longues WorkManager qui utilisent foreground service peuvent consommer/exhauster le quota JobScheduler; pour un long transfert déclenché explicitement par l'utilisateur, UIDT est à privilégier lorsque ses conditions sont satisfaites. WorkManager reste adapté aux travaux courts, interrompables, avec reprise et backoff.

Références officielles:
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running
- https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
