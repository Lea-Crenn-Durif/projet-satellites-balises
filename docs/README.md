# Conception : l'essentiel

Ce document répond, en une image et quelques lignes chacune, aux questions du §7 du sujet : comment
le projet est organisé et pourquoi. Pour lancer l'application et suivre la démo, voir le
[README du projet](../README.md).

---

## 1. Une règle d'architecture : tout dépend du modèle, le modèle ne dépend de rien

![Paquetages et sens des dépendances](diagrammes/arch1-couches.png)

- **`modele`** contient toute la simulation et n'importe ni Swing, ni Nicellipse, ni ANTLR
  (vérifié automatiquement par `ArchitectureTest`). Il se teste seul, sans fenêtre.
- **`vue`**, **`langage`** et **`persistance`** sont branchés autour. On peut changer l'affichage, la syntaxe
  ou le format de sauvegarde sans toucher au modèle.
- **`application`** assemble le tout (`Application.main`) et reçoit les clics de l'utilisateur.

## 2. Ce que fait l'utilisateur

![Cas d'utilisation](diagrammes/uc0-vue-ensemble.png)

## 3. Le modèle de la simulation

![Modèle, vue d'ensemble](diagrammes/cl0-vue-ensemble.png)

- **`Simulation`** fait avancer le temps pas par pas, toujours dans le même ordre : commandes prévues,
  satellites, balises, communications, puis « pas terminé ».
- **`Monde`** contient les entités. **`Entite`** a deux sortes : **`Satellite`** (ciel) et **`Balise`** (mer).
- Chaque entité délègue ce qui varie : son **déplacement** (`Deplacement`, 6 variantes), et pour une balise
  son **activité** (`Activite`), sa **mémoire** et ses **instruments**.
- **`FabriqueEntites`** et ses deux monteurs créent les entités : valeurs par défaut et refus des
  configurations fausses au même endroit.

## 4. Les comportements et les interactions

![Cycle d'une balise](diagrammes/etat1-balise.png)

- **Patron État** : chaque activité de la balise est une classe qui décide de la suivante. Aucun `switch`.
- **Quand remonter** est une stratégie : mémoire pleine, durée, ou les deux avec un « ou ».

![Un transfert](diagrammes/seq2-transfert.png)

- **Patron Médiateur** : la balise et le satellite ne se connaissent pas. `GestionnaireCommunications` choisit
  le satellite disponible le plus proche qui couvre la balise, puis fait avancer un `Transfert` de
  « débit » mesures par pas, jusqu'à la fin ou la rupture.
- **Vers l'écran** : le modèle publie des événements à l'`EventHandler` du cours ; la vue et le panneau
  d'observation s'y abonnent. Ajouter un affichage, c'est ajouter un abonné.

## 5. Les capteurs et les mesures

- Un **instrument** ne fabrique pas ses valeurs : il les lit dans un **`Environnement`** commun (un champ par
  grandeur, qui dépend du lieu et du pas). Deux balises au même endroit mesurent donc la même chose, et les
  tests remplacent l'océan par des valeurs fixes.
- Une **`Mesure`** garde l'instrument, le pas, la position et ses valeurs (grandeur, unité, valeur).
  Le courantomètre en donne deux : vitesse et direction.
- La **mémoire** d'une balise a une capacité ; pleine, elle refuse la mesure. Le transfert prend les plus
  anciennes d'abord.

## 6. Le langage : représentation abstraite, analyseur, interpréteur

![Arbre abstrait d'un programme](diagrammes/cl11-langage-arbre.png)

- **L'arbre abstrait** (`langage.arbre`) existe seul : une classe par instruction, sans ANTLR ni modèle.
  On peut l'écrire à la main en Java, ce que font les tests.

![Du texte aux commandes](diagrammes/seq3-interpretation.png)

- **L'analyseur** : la grammaire ANTLR (`SatellitesBalises.g4`, une instruction par ligne) produit un arbre
  syntaxique, que `ConstructeurArbre` traduit en arbre abstrait. Erreur : ligne et colonne.
- **L'interpréteur** est un visiteur de l'arbre : il vérifie chaque nom, puis transforme chaque instruction
  en **commande datée** (`attendre n` décale les suivantes). Une seule erreur, et rien n'est planifié.
- Les noms de déplacements et d'instruments viennent des **catalogues** du modèle : en ajouter un ne change
  pas la grammaire.

## 7. La sauvegarde et la reprise

![Sauvegarde puis reprise](diagrammes/seq4-sauvegarde.png)

- **Sérialisation Java** de la `Simulation` : tout ce qu'elle référence est écrit avec elle, et un objet
  partagé reste partagé après relecture (un transfert pointe toujours sur la balise du monde).
- **Écriture sûre** : un fichier temporaire, puis remplacement d'un seul coup. L'`EventHandler` n'est pas
  sauvegardé : `rebrancher()` le redonne après lecture, et l'écran se redessine.

---

## Les 11 décisions, et pourquoi

| | Choix | Pourquoi | Dans le code |
| --- | --- | --- | --- |
| D1 | Temps en pas discrets, ordre fixe | Résultats reproductibles, donc testables | `Simulation.avancerDUnPas()` |
| D2 | Minuterie Swing | Tout se passe sur le fil d'affichage : une action de l'utilisateur tombe toujours entre deux pas | `BoucleTempsReel` |
| D3 | Fabrique, monteurs, catalogues | Défauts et validations au même endroit ; une variante de plus = une ligne de catalogue | `FabriqueEntites`, `Catalogue<T>` |
| D4 | État + Stratégie | Une classe par activité, des conditions combinables, pas de `switch` | `Activite`, `ConditionRemontee` |
| D5 | Médiateur | Balise et satellite indépendants ; les règles de communication en un seul endroit | `GestionnaireCommunications` |
| D6 | EventHandler du cours | Le modèle ignore la vue ; un affichage de plus = un abonné de plus | `Evenement…`, `Ecouteur…` |
| D7 | Visiteur | Pas d'`instanceof` ; le compilateur oblige à traiter chaque type d'entité | `FabriqueVues` |
| D8 | Environnement partagé | Mesures cohérentes entre balises, tests déterministes | `EnvironnementSimule` |
| D9 | Commandes datées | Jamais de modification en plein pas ; « attendre » = décaler une date ; se sauvegardent | `CommandeSimulation` |
| D10 | ANTLR → arbre → visiteur | Syntaxe et sens séparés, erreurs précises, tout ou rien | `AnalyseurProgramme`, `InterpreteurProgramme` |
| D11 | Sérialisation Java | Les liens entre objets sont conservés sans code ; écriture sûre | `DepotSimulationSerialisation` |
