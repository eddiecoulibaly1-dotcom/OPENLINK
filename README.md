# OPENLINK RF Mobile

**OPENLINK RF Mobile est une application Android open-source qui analyse et optimise la connectivité Internet, réduit la consommation de données et améliore les téléchargements, sans équipement externe.**

## Objectif

Aider l'utilisateur à tirer le meilleur parti des connexions Internet **déjà accessibles et autorisées** depuis son téléphone Android : diagnostic, Wi-Fi public/community dont l'accès est autorisé, optimisation de données, cache local et téléchargements contrôlés.

OPENLINK ne crée pas une connexion à partir des ondes ambiantes, ne contourne pas les protections des opérateurs, ne décrypte pas les communications et ne se connecte pas à des réseaux privés sans permission.

## État au 1er décembre 2026

- Prototype source local : P2.2-G (reprise HTTP persistante), P2.2-H (modèle WorkManager/UIDT) et P2.2-I (conseiller d'accès réseau).
- **246 checks modèles, statiques, stubs et politiques réussis** dans l'espace de travail local.
- P2.2-I : 13 tests autonomes; les règles Wi-Fi-only imposent le transport Wi-Fi et le Wi-Fi n'est jamais supposé gratuit.
- **Non démontré** : build Android complet, APK, test HTTPS réel, test sur téléphone.
- **Source applicative pas encore importée dans ce dépôt**; ce dépôt contient documentation et un petit modèle autonome, en attendant l'import complet.

## Fonctionnalités du prototype

- Diagnostics réseau via APIs Android; distinction Internet validé, réseau mesuré, Data Saver et débit estimé.
- Scan Wi-Fi soumis aux permissions, throttling et décisions Android; suggestion d'accès réseau avec approbation système.
- Cache local-first opt-in.
- Téléchargements HTTPS bornés, budget data local, DNS strict, redirects contrôlés, ETag et reprise Range/If-Range.
- Modèle conseiller d'accès réseau: réseau absent, portail captif, réseau restreint/local-only, Internet non validé, roaming, Wi-Fi-only, réseau mesuré et Data Saver.
- Tests modèles sans réseau; aucune promesse de connexion gratuite.

## Limites fondamentales

Android et le matériel/opérateur contrôlent les radios, l'accès aux réseaux, le basculement système et les capacités de scan. L'application peut diagnostiquer et optimiser les accès existants, mais ne peut garantir une connexion si aucun accès Internet autorisé n'est disponible.

## Suivi

- [Roadmap](docs/ROADMAP.md)
- [Limites Android et radio](docs/PLATFORM_LIMITS.md)
- [P2.2-I Network Access Advisor](docs/P2_2I_NETWORK_ACCESS_ADVISOR.md)
- [Issue — import source et build CI](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/issues/1)

Le code et les validations doivent être importés et reproduits par CI avant toute déclaration de release.
