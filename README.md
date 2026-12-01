# OPENLINK RF Mobile

**OPENLINK RF Mobile est une application Android open-source qui analyse et optimise la connectivité Internet, réduit la consommation de données et améliore les téléchargements, sans équipement externe.**

## Objectif

Aider l'utilisateur à tirer le meilleur parti des connexions Internet **déjà accessibles et autorisées** depuis son téléphone Android : diagnostic, Wi-Fi public/community dont l'accès est autorisé, optimisation de données, cache local et téléchargements contrôlés.

OPENLINK ne crée pas une connexion à partir des ondes ambiantes, ne contourne pas les protections des opérateurs, ne décrypte pas les communications et ne se connecte pas à des réseaux privés sans permission.

## État au 1er décembre 2026

- Prototype source local : P2.2-G (reprise HTTP persistante) + P2.2-H (modèle de choix WorkManager/UIDT).
- 233 checks modèles, statiques et compilation de stubs réussis dans l'espace de travail.
- **Non démontré** : build Android complet, APK, test HTTPS réel, test sur téléphone.
- **Source applicative pas encore importée dans ce dépôt**; ce dépôt démarre comme documentation/roadmap et une issue de suivi a été créée.

## Fonctionnalités du prototype

- Diagnostics réseau via APIs Android; distinction Internet validé, réseau mesuré, Data Saver et débit estimé.
- Scan Wi-Fi soumis aux permissions, throttling et décisions Android; suggestion d'accès réseau avec approbation système.
- Cache local-first opt-in.
- Téléchargements HTTPS bornés, budget data local, DNS strict, redirects contrôlés, ETag et reprise Range/If-Range.
- Tests modèles sans réseau; aucune promesse de connexion gratuite.

## Limites fondamentales

Android et le matériel/opérateur contrôlent les radios, l'accès aux réseaux, le basculement système et les capacités de scan. L'application peut diagnostiquer et optimiser les accès existants, mais ne peut garantir une connexion si aucun accès Internet autorisé n'est disponible.

## Suivi

- [Roadmap](docs/ROADMAP.md)
- [Limites Android et radio](docs/PLATFORM_LIMITS.md)
- [P2.2-H UIDT research](docs/P2.2H_UIDT.md)
- [Issue — import source et build CI](https://github.com/eddiecoulibaly1-dotcom/OPENLINK/issues/1)

Le code et les validations doivent être importés et reproduits par CI avant toute déclaration de release.