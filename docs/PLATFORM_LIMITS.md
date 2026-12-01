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

