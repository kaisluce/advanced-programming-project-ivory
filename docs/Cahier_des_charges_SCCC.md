# Cahier des charges – Supply Chain Command Center (Solvana Pharma)

Projet commun Advanced Programming (Spring Boot) × Secure Coding · EFREI 2026-2027 · Version 1.0 du 8 décembre 2026

## 0. Informations du document

Ce cahier des charges fixe ce que l'équipe doit livrer au plus tard le 20 janvier 2027 à 23:59 : une seule application, le Supply Chain Command Center (SCCC), qui satisfait à la fois le sujet d'Advanced Programming et les exigences du projet Secure Coding. Il sert de référence pour le backlog, la recette et le Report.md.

### Sources

| Réf. | Document | Ce qui en est tiré |
| --- | --- | --- |
| S1 | The Project.pdf – Advanced Programming (J. Augustin, ST2APR 2026-27) | Besoin fonctionnel, profils, cadre technique, règles IA, notation, livrables |
| S2 | Projets\_Secure\_Coding\_ING3\_I3-SE\_EFREI.docx | Sujet 1 CyberShield (Java), tests de sécurité, livrables, soutenance, consignes |
| S3 | Livrables ISM (dossier « UML diagrams from ISM course ») : diagramme de cas d'utilisation, diagramme de classes, dossiers UC 2 à 15, liste d'affectation | Conception fonctionnelle à réaliser |
| S4 | Dépôt GitHub kaisluce/advanced-programming-project-ivory (commit initial 12bbdd5) | État de départ : squelette Spring Boot 4.2.0, Java 21, Maven Wrapper, aucune route |

### Conventions

- **Identifiants** : EF = exigence fonctionnelle, RG = règle de gestion, SEC = exigence de sécurité, ENF = exigence non fonctionnelle, RGPD / PH = conformité, CT = contrainte technique, DCL = entrée du journal des changements de conception.
- **Priorité (MoSCoW)** : M = obligatoire (conditionne la note), S = attendu (forte valeur ou option bonus retenue), C = si le temps le permet, W = hors version 1.0.
- **Origine** : AP = imposé par Advanced Programming, SC = imposé par Secure Coding, ISM = conception ISM à respecter, EQ = proposition de l'équipe, à valider en revue.
- **Numérotation des cas d'utilisation** : celle du diagramme de séance et de la liste d'affectation ISM (UC1 à UC15). Les autres numérotations trouvées dans les livrables ISM sont abandonnées (DCL-01).
- **Langue** : ce document est en français. Le Report.md, la vidéo et la soutenance AP sont en anglais (S1 §2).

## 1. Contexte et objectifs

Solvana Pharma, distributeur pharmaceutique fictif, veut un poste de pilotage unique de son réseau : stock en temps réel par site et par lot, mode de transport recommandé pour chaque expédition, traçabilité de chaque lot jusqu'au rappel, et alertes envoyées aux bonnes personnes avant que le problème ne survienne.

### 1.1 Deux cours, une application

- **Advanced Programming (AP)** : l'équipe joue le rôle de l'équipe de développement. Les étudiants ISM ont conçu la solution ; l'équipe la réalise fidèlement, la corrige quand un diagramme est incomplet ou irréalisable, et trace chaque écart dans un journal des changements de conception (annexe A). Le backend Spring Boot est imposé.
- **Secure Coding (SC)** : le groupe choisit le sujet 1 CyberShield (Java) ou propose son propre sujet, validé par l'enseignant. Hypothèse retenue : le SCCC est proposé comme sujet propre et intègre toutes les fonctionnalités attendues de CyberShield (comptes et rôles, mots de passe dérivés et salés, journalisation, détection de comportements suspects, tableau de bord de sécurité, gestion d'erreurs sans fuite). Validation à obtenir (§17, Q1).

### 1.2 L'entreprise et son réseau

| Élément | Échelle illustrative (S1) |
| --- | --- |
| Points de délivrance aux patients (pharmacies, hôpitaux, canal en ligne) | environ 250 sites dans 5 pays |
| Centres de distribution régionaux (certains avec stockage froid) | 8 |
| Fournisseurs | 10 |
| Modes de transport | 4 : camion frigorifique, fret aérien à température contrôlée, camion standard, coursier spécialisé |

Solvana ne fabrique rien : elle reçoit les médicaments des fournisseurs, les stocke dans ses centres et les livre aux sites. Chaque unité porte un numéro de lot et une date de péremption suivis jusqu'au patient. La demande peut bondir sans prévenir (épidémie de grippe, alerte sanitaire, pénurie ailleurs).

### 1.3 Problèmes actuels et objectifs

| Problème actuel | Conséquence | Objectif du SCCC | Exigences |
| --- | --- | --- | --- |
| Stock suivi dans des outils et tableurs disparates | Personne ne sait ce qu'un site peut délivrer maintenant | Vue unique du stock par site et par lot, toujours à jour | EF-STK |
| Ventes en ligne et en officine rapprochées le soir | Les deux canaux vendent les mêmes unités | Pool de stock partagé entre canaux (option) | EF-STK-12 à 14 |
| Transport choisi par téléphone ou e-mail | Coûts, retards, chaîne du froid rompue | Recommandation expliquée pour chaque expédition | EF-SHP, RG-REC |
| Péremption suivie site par site | Gaspillage évitable | FEFO sur tout le réseau et alertes de péremption | RG-01, EF-ALR |
| Lots non tracés à l'échelle du réseau | Rappels lents et incomplets | Tracer un lot en quelques secondes et le rappeler | EF-TRC, EF-RCL |
| Problèmes découverts après coup | Ruptures, vaccins perdus | Alertes proactives aux bonnes personnes | EF-ALR |
| Ancien outil de suivi alimentant des rapports de conformité | Un rapport peut cesser de fonctionner sans que personne ne le voie | Retrait sécurisé, continuité prouvée | EF-LEG |
| (SC) Accès mal maîtrisés, événements anormaux non repérés | Abus ou fuite de données | Contrôle d'accès strict, journalisation, détection | SEC, EF-AUD |

### 1.4 Objectifs mesurables du projet

1. Toutes les exigences de priorité M démontrées de bout en bout le jour de la soutenance.
2. Trois options complètes livrées pour être éligible au bonus AP.
3. Application complète démarrée en une commande (`docker compose up`) sur une machine vierge, avec données de démonstration.
4. Aucun secret dans le dépôt, aucune stack trace renvoyée au client, contrôle d'accès vérifié côté serveur sur 100 % des endpoints.
5. Chaque membre capable d'expliquer, seul, le code et les choix de l'équipe (soutenances individuelles AP et SC).

## 2. Périmètre et priorités

La version 1.0 couvre les 6 fonctionnalités obligatoires d'AP, les 7 fonctionnalités attendues du sujet CyberShield, et 3 options choisies parce que leur conception ISM existe déjà.

### 2.1 Obligatoire – Advanced Programming (S1, partie 1)

| Fonctionnalité | Contenu attendu | UC ISM | Prio |
| --- | --- | --- | --- |
| Utilisateurs, rôles et accès | 5 profils authentifiés ; chacun ne voit et ne fait que ce que son rôle et son site ou sa région permettent ; l'administrateur gère les comptes et les données de référence | UC2, UC4 | M |
| Visibilité du stock | Vue unique et à jour par site et par lot (quantité, péremption, statut), mouvements de stock, tableau de bord minimal de 3 ou 4 indicateurs justifiés | UC3, UC14, UC8 | M |
| Gestion des expéditions | Expédition planifiée et suivie pour chaque commande, mode recommandé (coût, délai, chaîne du froid), lots les plus proches de péremption en premier, règle expliquée ; sites et fournisseurs consultent commandes et livraisons entrantes | UC7, UC9, UC6 | M |
| Traçabilité et rappel | Tracer un lot sur tout le réseau, identifier chaque site qui l'a reçu, traiter un problème qualité, déclencher un rappel réseau | UC12, UC11 | M |
| Alertes proactives | Stock bas et lots proches de péremption, seuils définis et documentés par l'équipe | UC5 | M |
| Retrait de l'ancien outil de suivi | Prouver que chaque rapport ou processus qui en dépendait continue de fonctionner | aucun (non modélisé par ISM) | M |

### 2.2 Obligatoire – Secure Coding (S2, sujet 1 CyberShield)

| Fonctionnalité CyberShield | Intégration dans le SCCC | Prio |
| --- | --- | --- |
| Gestion des utilisateurs : création, consultation, modification, désactivation | UC2, EF-USR | M |
| Authentification : connexion, déconnexion, mots de passe dérivés avec sel individuel | EF-AUTH, SEC-01 | M |
| Rôles et permissions vérifiés dans la logique métier | Matrice §3, SEC-04, SEC-05 | M |
| Journalisation : connexions réussies et échouées, déconnexions, modifications de comptes, refus d'accès, sans secret | EF-AUD-01 à 04 | M |
| Détection de comportements suspects : échecs consécutifs, série d'actions interdites | EF-AUD-05, EF-AUD-06 | M |
| Tableau de bord : utilisateurs, événements récents, alertes | EF-DSH-05 | M |
| Gestion des erreurs utile, sans information sensible | SEC-08, SEC-09 | M |

### 2.3 Options retenues pour le bonus AP

Le bonus exige 3 options **complètes**. Les trois retenues sont celles dont ISM a déjà livré la conception, ce qui réduit le risque.

| Option (S1) | Pourquoi ce choix | UC | Prio |
| --- | --- | --- | --- |
| Réapprovisionnement intelligent : commande automatique sous le seuil, FEFO, demande exceptionnelle du pharmacien revue par le planificateur | UC15 spécifié par trois étudiants ; s'appuie sur l'alerte stock bas, déjà obligatoire | UC1, UC15 | S |
| Revue et ajustement de la recommandation de transport par le planificateur, avec contrôle d'impact (coût, délai, froid, stock) | UC13 et UC10 spécifiés en détail (versions, verrouillage optimiste, cycle de vie) | UC13, UC10 | S |
| Pool de stock unique officine + en ligne : une vente sur un canal se reflète immédiatement partout | La règle « disponible = physique − réservé en ligne » est déjà posée par UC14 | UC3, UC14 | S |

L'accès restreint des partenaires fournisseurs (UC6) est traité comme obligatoire, car la fonctionnalité obligatoire « expéditions » exige que les fournisseurs consultent leurs commandes. Il ne compte donc pas parmi les 3 options (DCL-15, à confirmer : §17, Q5).

### 2.4 Options et extensions non retenues

| Élément | Prio | Remarque |
| --- | --- | --- |
| Surveillance de la chaîne du froid (relevés, alertes température) | C | Classe TemperatureReading déjà proposée par ISM |
| Indicateur d'empreinte environnementale par expédition | C | CO2 par mode × distance de la liaison |
| Interface multilingue | C | Textes externalisés dès le départ (ENF-08), donc peu coûteux |
| Prévision par IA, assistant conversationnel, mode simulation | W | Trop coûteux pour le calendrier |
| SC : double facteur simulé, export des journaux | C | EF-AUTH-09, EF-AUD-04 |
| SC : politique de verrouillage configurable | S | Quasi gratuite avec EF-AUD-05 |

### 2.5 Hors périmètre

- Données réelles de personnes, patients ou entreprises : uniquement des données fictives (S1 §8.3, S2).
- Intégration avec de vrais transporteurs, un ERP ou un système de paiement.
- Vente au patient (ordonnances, facturation) : le canal en ligne est simulé par des réservations de stock agrégées, sans donnée patient.
- Mise en production réelle : la solution reste un prototype pédagogique, et ses limites seront écrites (S2, consignes).

## 3. Acteurs, profils et droits

Cinq profils humains, un seul rôle par compte, et une portée (réseau, région, site ou organisation) qui filtre toutes les données côté serveur.

### 3.1 Profils

| Rôle (code) | Profil | Portée des données | Rattachement obligatoire |
| --- | --- | --- | --- |
| ADMIN | Administrateur : supervision du réseau, des utilisateurs et des données de référence ; voit tous les tableaux de bord et toutes les alertes | Réseau | Aucun |
| REGIONAL\_PLANNER | Planificateur régional : expéditions et réapprovisionnement de sa région, revue et ajustement des recommandations | Sa région | Une région (DCL-03) |
| PHARMACIST | Pharmacien / responsable de site : stock et livraisons entrantes de son site, demande exceptionnelle | Son site | Un site (pharmacie, hôpital, canal en ligne ou centre de distribution) |
| QUALITY\_OFFICER | Responsable qualité / réglementaire : problèmes qualité ; seul profil autorisé à déclencher un rappel réseau | Réseau | Aucun |
| PARTNER | Partenaire fournisseur ou transporteur : vue externe en lecture seule, limitée à ses commandes et expéditions | Son organisation | Un fournisseur |

Systèmes externes : service e-mail (activation, réinitialisation, notifications), ancien outil de suivi (à retirer), canal de vente en ligne (simulé par une API de réservation).

### 3.2 Matrice des droits

Légende : **Tout** = tout le réseau ; **Région**, **Site**, **Orga** = limité à la portée de l'utilisateur ; **L** = lecture seule ; **—** = refusé (403, ou 404 si la ressource existe hors portée).

| Capacité | ADMIN | PLANNER | PHARMACIST | QUALITY | PARTNER |
| --- | --- | --- | --- | --- | --- |
| Gérer les utilisateurs (UC2) | Tout | — | — | — | — |
| Gérer les données de référence (UC4) | Tout | — | — | — | — |
| Configurer seuils et paramètres d'alerte | Tout | — | — | — | — |
| Consulter le stock par lot (UC14) | Tout L | Région L | Site | Tout L | — |
| Enregistrer un mouvement de stock (UC3) | — | — | Site | — | — |
| Demander un réapprovisionnement exceptionnel (UC15) | — | — | Site | — | — |
| Valider ou rejeter les réapprovisionnements (UC1) | L | Région | — | — | — |
| Planifier et suivre les expéditions (UC7) | Tout L | Région | — | — | — |
| Revoir et ajuster une recommandation (UC13, UC10) | Tout L | Région | — | — | — |
| Voir les livraisons entrantes (UC9) | Tout L | Région L | Site L | — | Orga L |
| Voir les commandes (UC6) | Tout L | Région L | Site L | — | Orga L |
| Tracer un lot | Tout L | Région L | — | Tout | — |
| Traiter un problème qualité (UC12) | — | — | Signaler (Site) | Tout | — |
| Déclencher un rappel réseau (UC11) | — | — | — | Tout | — |
| Consulter et traiter les alertes (UC5) | Tout | Les siennes | Les siennes | Les siennes | — |
| Tableau de bord opérationnel (UC8) | Tout | Région | — | — | — |
| Tableau de bord sécurité et journal d'audit | Tout | — | — | — | — |
| Rapports de conformité (ex-ancien outil) | Tout | — | — | Tout | — |
| Consulter son profil, changer son mot de passe | Oui | Oui | Oui | Oui | Oui |

Les listes de référence nécessaires aux écrans (produits, modes de transport, sites de la portée) sont lisibles par tout utilisateur authentifié, filtrées par sa portée.

### 3.3 Règles d'accès

- **RG-ACC-01** Refus par défaut : un endpoint sans règle explicite est inaccessible.
- **RG-ACC-02** Chaque requête vérifie le rôle **et** la portée, dans la couche service, jamais seulement dans le frontend.
- **RG-ACC-03** Fonction interdite au rôle → 403 ; ressource existante hors portée → 404 (on ne révèle pas son existence). Les deux sont journalisés en ACCESS\_DENIED.
- **RG-ACC-04** Un utilisateur ne peut jamais modifier son propre rôle, son rattachement ou son statut.
- **RG-ACC-05** Un compte INACTIVE, PENDING ou verrouillé ne peut pas se connecter ; sa désactivation révoque immédiatement ses sessions.

## 4. Vue d'ensemble du système

Le SCCC est une API REST Spring Boot consommée par un frontend web unique, qui adapte ses écrans au profil connecté ; il dialogue avec trois systèmes externes.

*[Schéma : contexte du système · 5 profils, 3 systèmes externes — voir la version en ligne du document](https://claude.ai/artifact/DaQvfcSaTFMf5B9T4uvot5)*

Le frontend n'accède jamais à la base : toutes les règles d'accès, de stock et de sécurité vivent dans l'API, qui est la seule à parler aux systèmes externes.

### 4.1 Catalogue des cas d'utilisation

| N° | Cas d'utilisation | Acteur principal | Relations ISM | Statut | Spécification ISM disponible |
| --- | --- | --- | --- | --- | --- |
| UC1 | Manage Replenishment | Planificateur | Étend UC3 (stock sous seuil) | Option bonus | Aucune : à compléter par l'équipe (EF-REP-01, 02) |
| UC2 | Manage Users | Administrateur | Spécialise Manage Network | M | « 2 – Manage Users » (très détaillé, 21 écrans) |
| UC3 | Manage Stock | Pharmacien | Inclut UC14 ; étendu par UC1 | M | « 3 – Manage Stock » |
| UC4 | Manage Data | Administrateur | Spécialise Manage Network | M | « Use Case 4 – Manage Data » |
| UC5 | Manage Alerts | Administrateur | Spécialise Manage Network | M | « Manage Alert » (cycle de vie détaillé) |
| UC6 | View Orders | Partenaire fournisseur | — | M | « View Orders » + prototype HTML |
| UC7 | Manage Shipment | Planificateur | Étendu par UC13 | M | « 7 – Manage Shipment » (deux versions) |
| UC8 | View Dashboard | Administrateur (+ planificateur, DCL-17) | — | M | « View dashboard » (fichier numéroté 1 par erreur) |
| UC9 | View Incoming Deliveries | Pharmacien | — | M | « 9 – View incoming deliveries » |
| UC10 | Adjust System Recommendation | Planificateur | Étend UC13 | Option bonus | « UC10 » et « 10 – Adjust » (règles R1 à R8) |
| UC11 | Trigger Network-Wide Recall | Responsable qualité | Étend UC12 (gravité critique) | M | Trois versions, dont « 11 – Trigger a network-wide recall » |
| UC12 | Handle Quality Issue | Responsable qualité | — | M | « 12 – Handle Quality Issue » |
| UC13 | Review System Recommendation | Planificateur | Étend UC7 | Option bonus | « 13 – Review System Recommendation » |
| UC14 | View Site Stock | Pharmacien | Inclus dans UC3 | M | « 14 – View Site Stock » (règles BR1 à BR5) |
| UC15 | Request Exceptional Replenishment | Pharmacien | — | Option bonus | Trois versions, dont « 15 – Request exceptional replenishment » |

### 4.2 Cas transverses ajoutés par l'équipe

ISM n'a pas modélisé ces cas, pourtant exigés par AP ou SC (DCL-13) :

| N° | Cas | Acteur | Exigé par |
| --- | --- | --- | --- |
| UC0 | S'authentifier, se déconnecter, activer son compte, changer son mot de passe | Tous | AP (accès authentifié), SC |
| UC16 | Retirer l'ancien outil de suivi | Administrateur | AP (fonctionnalité obligatoire) |
| UC17 | Consulter le journal d'audit et le tableau de bord sécurité | Administrateur | SC |
| UC18 | Vendre ou réserver en ligne (canal simulé) | Système externe | Option pool partagé |

## 5. Exigences fonctionnelles – socle

Le socle (authentification, utilisateurs, données de référence) est livré en premier : toutes les autres fonctions dépendent du rôle et de la portée qu'il définit.

### 5.1 Authentification et session (UC0)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-AUTH-01 | Connexion par e-mail professionnel et mot de passe | Un compte ACTIVE se connecte ; PENDING, INACTIVE ou verrouillé est refusé avec le même message générique | M | SC, UC2 |
| EF-AUTH-02 | Déconnexion qui invalide la session côté serveur | Après déconnexion, réutiliser l'ancien cookie renvoie 401 | M | SC |
| EF-AUTH-03 | Expiration après 30 min d'inactivité et 8 h au maximum (configurables) | Requête après expiration → 401, redirection vers la connexion | M | UC2, EQ |
| EF-AUTH-04 | Activation du compte par lien à usage unique valable 72 h ; l'utilisateur choisit son mot de passe | Lien réutilisé ou expiré refusé ; statut PENDING → ACTIVE | M | UC2 BR7 |
| EF-AUTH-05 | Réinitialisation déclenchée par l'admin : lien unique valable 24 h, mot de passe courant invalidé | Refusée si le compte est INACTIVE ; l'admin ne voit jamais le mot de passe | M | UC2 A4 |
| EF-AUTH-06 | Politique de mot de passe : 12 caractères minimum, 128 maximum, refus des mots de passe courants (liste embarquée), pas de règle de composition imposée | Mot de passe de 11 caractères ou « Password1234 » refusé avec un message clair | M | SC, EQ |
| EF-AUTH-07 | Message d'échec identique quel que soit le motif (compte inconnu, mot de passe faux, compte inactif) | Test : les réponses sont identiques en contenu et en code | M | SC |
| EF-AUTH-08 | Changer son mot de passe depuis son profil, ancien mot de passe exigé | Ancien mot de passe faux → refus journalisé | S | EQ |
| EF-AUTH-09 | Double facteur simulé (code à usage unique reçu par e-mail de test) | Connexion complète seulement après le code | C | SC extension |

### 5.2 Gestion des utilisateurs (UC2)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-USR-01 | Lister et rechercher les utilisateurs (nom, e-mail), filtres rôle, site, statut, pagination | Réponse en moins de 2 s ; aucun résultat → « Aucun utilisateur » avec « Effacer les filtres » | M | UC2 A1 |
| EF-USR-02 | Créer un utilisateur : nom, prénom, e-mail professionnel, téléphone facultatif, rôle, rattachement selon le rôle (RG-USR-02) | Compte créé en PENDING, e-mail d'activation envoyé, audit USER\_CREATED | M | UC2, SC |
| EF-USR-03 | Modifier un utilisateur ; un changement de rôle ou de rattachement affiche une confirmation avant / après | Audit USER\_MODIFIED avec anciennes et nouvelles valeurs | M | UC2 A2 |
| EF-USR-04 | Désactiver (motif obligatoire) ou réactiver ; jamais de suppression physique | Statut INACTIVE, sessions du compte révoquées immédiatement, audit avec le motif | M | UC2 A3, SC |
| EF-USR-05 | Interdire de désactiver son propre compte et de désactiver ou rétrograder le dernier administrateur actif | Refus explicite, rien n'est modifié | M | UC2 U1, U2 |
| EF-USR-06 | E-mail unique parmi tous les comptes, actifs ou non, sans tenir compte de la casse | Doublon → erreur sur le champ, avec proposition de réactiver le compte existant | M | UC2 BR2 |
| EF-USR-07 | Fiche utilisateur avec l'historique des actions faites sur le compte | Historique issu du journal d'audit, en lecture seule | S | UC2 A1.4 |
| EF-USR-08 | Deux administrateurs modifient le même compte : le second enregistrement est refusé | Réponse 409, invitation à recharger | S | UC2 U4 |
| EF-USR-09 | Aucune API ne permet à un utilisateur de modifier son rôle, son rattachement ou son statut | Champ ignoré ou refus 403, tentative journalisée | M | SC tests |
| EF-USR-10 | Service e-mail indisponible : compte conservé, e-mail mis en file et renvoyé | Avertissement à l'administrateur | C | UC2 E4 |

**RG-USR-02 – rattachement selon le rôle** : PHARMACIST → un site ; REGIONAL\_PLANNER → une région ; PARTNER → un fournisseur ; ADMIN et QUALITY\_OFFICER → aucun.

### 5.3 Données de référence (UC4)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-REF-01 | Créer, consulter, modifier et désactiver régions, sites (centre de distribution, pharmacie, hôpital, canal en ligne), produits, fournisseurs, modes de transport et liaisons de transport (coût, durée) | Aucune suppression physique d'un objet référencé ; audit REFERENCE\_DATA\_CHANGED | M | AP, UC4 |
| EF-REF-02 | Créer et consulter les lots : numéro officiel, produit, fournisseur, date de péremption ; toute modification de péremption est tracée | Numéro de lot unique par produit | M | AP, UC4 |
| EF-REF-03 | Recherche par catégorie avec filtres, fiche détail, messages explicites (introuvable, données invalides, erreur d'enregistrement) | Aucun message de succès en cas d'échec | M | UC4 A1 à A4 |
| EF-REF-04 | Contrôles de cohérence : code officiel produit unique, plage de température obligatoire pour un produit thermosensible, stockage froid exigé du centre qui le détient | Donnée incohérente refusée (400) | S | EQ |
| EF-REF-05 | Seuil de réapprovisionnement et niveau cible par site et par produit, modifiables par l'admin | Effet immédiat sur les alertes de stock bas | M | AP, RG-05 |
| EF-REF-06 | Paramètres globaux (délais de péremption, seuils de détection, poids de la recommandation) modifiables par l'admin, valeurs par défaut documentées | Chaque changement audité | M | AP, §10 |
| EF-REF-07 | Jeu de données fictif chargé automatiquement : 5 pays, 8 régions et centres, 250 sites, 10 fournisseurs, 4 modes, au moins 40 produits dont 8 thermosensibles, lots et stocks, un compte de démonstration par profil | Base prête après `docker compose up` | M | AP §8.3 |

## 6. Exigences fonctionnelles – stock, commandes et réapprovisionnement

Le stock est tenu au niveau du lot dans chaque site, et chaque mouvement le met à jour immédiatement : c'est la base du FEFO, de la traçabilité et du rappel.

### 6.1 Visibilité du stock (UC14)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-STK-01 | Stock d'un site par lot : produit, numéro de lot, péremption, quantités physique, réservée et disponible, statut (RG-03), tri FEFO ; résumé (lots, unités disponibles, lots bientôt périmés, périmés, sous le seuil) | Les valeurs affichées correspondent à la base après chaque mouvement | M | AP, UC14 |
| EF-STK-02 | Le pharmacien ne voit que son site | Accès à un autre site → 404 et ACCESS\_DENIED journalisé | M | UC14 BR5, SC |
| EF-STK-03 | Filtres produit, statut, « froid uniquement », recherche par numéro de lot | Aucun résultat → message et bouton de réinitialisation | S | UC14 A5 |
| EF-STK-04 | Vue réseau (admin, qualité) et vue régionale (planificateur), agrégées par site avec accès au détail | Couvre « chaque site et chaque lot » du brief | M | AP |
| EF-STK-05 | Livraisons entrantes du site et heure de la dernière mise à jour affichées avec le stock | Données plus vieilles que le seuil de fraîcheur signalées | S | UC14 A4 |
| EF-STK-06 | Historique des mouvements d'un site : date, type, lot, quantité, motif, auteur | Paginé, filtrable par lot et par période | M | AP |

### 6.2 Mouvements de stock (UC3)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-STK-07 | Saisir un mouvement lot par lot : entrée, sortie (délivrance), ajustement (inventaire, casse) ; motif obligatoire ; récapitulatif puis confirmation | Le lot qui expire le premier est proposé en tête | M | UC3 |
| EF-STK-08 | Refuser un lot inconnu, une sortie sur un lot périmé, rappelé ou en quarantaine, une quantité supérieure au disponible | Le stock n'est jamais négatif ; tentative sur un lot périmé → responsable qualité notifié | M | UC3 6a–6c |
| EF-STK-09 | Mouvement atomique | En cas d'erreur, aucune quantité ne change | M | UC3 |
| EF-STK-10 | Après chaque mouvement, contrôle du seuil | Alerte LOW\_STOCK ou STOCK\_OUT créée selon RG-ALR | M | AP, UC3 10a |
| EF-STK-11 | La réception d'une expédition crée les entrées lot par lot dans le site destinataire | Expédition DELIVERED → stock du site augmenté des quantités de chaque ligne | M | UC7 3a |

### 6.3 Pool de stock partagé entre canaux (option)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-STK-12 | API du canal en ligne simulé : réserver, confirmer ou annuler une commande en ligne sur un site | La réservation réduit immédiatement le disponible vu par tous les écrans | S | Option, UC14 BR1 |
| EF-STK-13 | Une vente en officine et une vente en ligne ne peuvent pas consommer la même unité | Test : deux ventes simultanées de la dernière unité → une seule réussit, l'autre reçoit 409 | S | Option |
| EF-STK-14 | Aucune donnée patient : les commandes en ligne n'apparaissent que comme quantités réservées agrégées | Aucune colonne d'identité patient en base | M | RGPD, UC14 BR4 |

### 6.4 Commandes (UC6)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-ORD-01 | Commande de site (centre → site) avec lignes produit × quantité, type, date souhaitée, statut (RG-ORD) | Cycle de vie respecté, transition invalide refusée | M | AP, ISM |
| EF-ORD-02 | Commande fournisseur (fournisseur → centre) avec ses lignes et ses expéditions | Visible par le planificateur de la région du centre | M | AP |
| EF-ORD-03 | Le partenaire voit la liste et le détail de ses seules commandes, en lecture seule, avec filtres statut et date | Commande d'un autre fournisseur → message non divulgatif (404) et ACCESS\_DENIED journalisé | M | AP, UC6 |
| EF-ORD-04 | Le pharmacien consulte les commandes de son site et leur avancement | Statut et expéditions liées visibles | M | AP |

### 6.5 Réapprovisionnement intelligent (option, UC1 et UC15)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-REP-01 | Disponible sous le seuil → proposition de commande AUTOMATIC, quantité calculée par RG-06 | Une seule proposition ouverte par site × produit | S | Option, UC1 |
| EF-REP-02 | Le planificateur liste les propositions de sa région par urgence, puis valide, corrige la quantité ou rejette avec motif | Décision auditée ; commande validée → à expédier (UC7) | S | Option, UC1 |
| EF-REP-03 | Demande exceptionnelle : produits et quantités positives, date souhaitée, urgence, motif obligatoire | Quantité ≤ 0 ou motif vide → erreur sur le champ ; produit bloqué par un rappel → ligne refusée | S | UC15 |
| EF-REP-04 | Contrôle du stock du centre en FEFO ; si insuffisant, quantité manquante affichée et demande partielle possible | Demande SUBMITTED, alerte au planificateur de la région | S | UC15 5b |
| EF-REP-05 | Le planificateur approuve (VALIDATED) ou rejette avec motif ; le pharmacien est notifié | Notification visible dans le centre d'alertes du pharmacien | S | UC15, UC1 |

## 7. Exigences fonctionnelles – expéditions et recommandation de transport

Pour chaque commande validée, le système alloue les lots en FEFO, recommande un mode de transport avec sa justification, puis suit l'expédition jusqu'à la livraison ; la règle de recommandation est décrite en RG-REC (§10).

### 7.1 Planification et suivi (UC7)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-SHP-01 | Liste des commandes à expédier et des expéditions en cours de la région, triée par date souhaitée ; compteurs à expédier, en transit, en retard ; étiquette « 2–8 °C » pour les produits froids | Seules les commandes de la région du planificateur apparaissent | M | UC7 |
| EF-SHP-02 | Détail d'une commande : produits, quantités, site destinataire, date souhaitée, besoin de froid | — | M | UC7 |
| EF-SHP-03 | Allocation automatique des lots du centre en FEFO, lots non éligibles exclus (RG-01) | Un lot qui expirerait avant l'arrivée plus la durée de vie minimale n'est jamais choisi | M | AP, UC7 5b |
| EF-SHP-04 | Pour chaque mode : coût, durée, arrivée estimée, conformité froid ; un mode recommandé avec une justification lisible (« pourquoi ce mode », modes écartés et raison) | La justification affichée reproduit le calcul de RG-REC | M | AP, UC7 |
| EF-SHP-05 | Le planificateur garde le mode recommandé ou en choisit un autre, saisit la date de départ | Mode non frigorifique pour un produit froid → refus bloquant ; arrivée après la date souhaitée → avertissement | M | UC7 8a, 8b |
| EF-SHP-06 | Confirmation : expédition créée avec ses lignes lot × quantité, lots réservés dans le stock du centre, commande PLANNED, visible par le site destinataire | Tout ou rien ; aucune réservation orpheline après une erreur | M | UC7 |
| EF-SHP-07 | Stock insuffisant : expédition partielle proposée ; si refusée, la commande reste à expédier et une alerte stock bas est émise | Reliquat visible sur la commande | S | UC7 5a |
| EF-SHP-08 | Suivi des statuts : IN\_TRANSIT (stock du centre décrémenté), DELIVERED (entrée au site, EF-STK-11), CANCELLED avant départ (réservations libérées), INCIDENT | Transition invalide refusée (409) | M | UC7 3a |
| EF-SHP-09 | Arrivée estimée postérieure à la date souhaitée et confirmée → alerte DELAY | Planificateur et pharmacien destinataire notifiés | M | UC7 8b |
| EF-SHP-10 | Chaque ligne d'expédition conserve le numéro de lot | Base de la traçabilité (EF-TRC-02) | M | AP, PH-01 |

### 7.2 Livraisons entrantes (UC9)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-SHP-11 | Le pharmacien voit les expéditions non livrées vers son site, triées par arrivée estimée : numéro, origine, mode, arrivée, statut ; détail des lignes (produit, lot, péremption, quantité) et état de la chaîne du froid | Aucune livraison → « Aucune livraison prévue » ; erreur → message et « Réessayer » | M | AP, UC9 |
| EF-SHP-12 | Livraisons portant une alerte ouverte (retard, rappel) mises en évidence par un libellé texte et une couleur | La couleur n'est jamais le seul indicateur | S | UC9 A3 |
| EF-SHP-13 | Filtres statut, produit, numéro de lot | — | S | UC9 A2 |
| EF-SHP-14 | Le partenaire voit les expéditions liées à ses commandes, en lecture seule | Aucune donnée d'un autre fournisseur | M | AP |

### 7.3 Revue et ajustement de la recommandation (option, UC13 et UC10)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-SHP-15 | Liste des recommandations PROPOSED de la région, la plus urgente d'abord ; détail avec deux alternatives comparées | Filtres site, urgence, froid | S | UC13 |
| EF-SHP-16 | Décisions : valider (VALIDATED, puis adoption qui crée l'expédition), rejeter avec motif, ajuster (UC10) | Aucune expédition ni réservation sans validation | S | UC13 |
| EF-SHP-17 | Ajuster le mode, le centre source (de la région), la date, les lots ou la quantité ; « Vérifier l'impact » simule sans rien écrire et affiche original et ajusté côte à côte (coût, arrivée, froid, FEFO, stock) | Simulation en moins de 2 s ; aucune écriture en base | S | UC10 |
| EF-SHP-18 | Chaîne du froid non dérogeable ; écart FEFO ou retard accepté seulement avec une justification d'au moins 20 caractères | Bouton de confirmation désactivé en cas d'erreur froid | S | UC10 R1, R2, A5 |
| EF-SHP-19 | Enregistrement en une transaction : nouvelle version (numéro + 1, lien vers la précédente, ADJUSTED), réservations libérées puis refaites, audit, alerte DELIVERY\_CHANGED au site | La proposition initiale n'est jamais écrasée | S | UC10 R7, M1–M5 |
| EF-SHP-20 | Recommandation validée, expédiée ou modifiée entre-temps → refus | Réponse 409 avec la version courante | S | UC10 A7 |
| EF-SHP-21 | Taux d'ajustement des recommandations affiché sur le tableau de bord | — | C | UC10 |

## 8. Exigences fonctionnelles – traçabilité, qualité et rappel

Tout lot doit pouvoir être tracé sur le réseau en quelques secondes ; seul le responsable qualité peut le bloquer partout, en deux temps (aperçu, puis confirmation explicite).

### 8.1 Traçabilité d'un lot

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-TRC-01 | Fiche d'un lot par numéro : produit, fournisseur, péremption, statut, stock actuel par site, historique des expéditions (origine, destination, dates, quantités) et des mouvements | Fiche complète pour un lot du jeu de démonstration | M | AP |
| EF-TRC-02 | Sites ayant reçu le lot = sites qui en détiennent du stock ∪ destinataires des expéditions qui le contiennent, sans doublon ; les incohérences (ligne sans destination, quantités incohérentes) sont signalées, jamais masquées | Un site qui a tout délivré apparaît quand même | M | AP, UC11 |
| EF-TRC-03 | Temps de réponse de la recherche | Moins de 2 s sur le jeu de démonstration | S | AP (« en quelques minutes ») |
| EF-TRC-04 | Export CSV de la traçabilité d'un lot pour le dossier de rappel | Fichier conforme aux colonnes affichées | C | EQ |

### 8.2 Problèmes qualité (UC12)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-QLT-01 | Déclarer un problème : lot, type (température, retour fournisseur, inspection, signalement de site), gravité (LOW, MEDIUM, HIGH, CRITICAL), description, date de détection | Responsable qualité : tout lot ; pharmacien : un lot de son site | M | UC12 |
| EF-QLT-02 | Liste des problèmes ouverts triée par gravité, détail, sites concernés (EF-TRC-02) | Aucun problème ouvert → message | M | UC12 |
| EF-QLT-03 | Décision avec commentaire obligatoire : quarantaine (lot QUARANTINED, sorties et expéditions bloquées), surveillance, clôture | Problème clôturé en lecture seule ; décision auditée et non modifiable | M | UC12 BR2, BR3, BR6 |
| EF-QLT-04 | Notification des pharmaciens et planificateurs des seuls sites concernés | Échec de notification → en attente et renvoyée, le cas réussit quand même | M | UC12 BR5, 10a |
| EF-QLT-05 | Gravité CRITICAL → accès direct au rappel (UC11) prérempli | — | M | UC12 7a |
| EF-QLT-06 | Actions correctives (type, description, date, statut) rattachées au problème | — | S | UC12, UC5 |

### 8.3 Rappel réseau (UC11)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-RCL-01 | Fonction réservée au rôle QUALITY\_OFFICER | Tout autre rôle → 403 et ACCESS\_DENIED journalisé | M | AP, UC11 A1 |
| EF-RCL-02 | Aperçu : numéro de lot, motif, référence du rapport qualité, notes → sites affectés et quantités, sans aucune écriture | Lot vide ou inconnu → erreur sur le champ | M | UC11 |
| EF-RCL-03 | Confirmation explicite (case à cocher et bouton distinct) : en une transaction, rappel créé (IN\_PROGRESS), lot RECALLED, audit RECALL\_TRIGGERED | Erreur → tout est annulé, aucun faux message de succès | M | UC11 A6 |
| EF-RCL-04 | Une alerte RECALL par site affecté (pharmacien du site, planificateur de la région) avec son statut de remise ; rappel ACTIVE, ou ACTIVE\_PARTIAL si des notifications échouent ; relance possible | Le nombre d'alertes égale le nombre de sites affectés | M | UC11 A5 |
| EF-RCL-05 | Effets immédiats : lot non délivrable et non expédiable, expéditions planifiées qui le contiennent bloquées et signalées, statut « Rappelé » visible dans toutes les vues | Tentative de sortie du lot → refus | M | AP, PH-02 |
| EF-RCL-06 | Suivi : accusé de réception par site, quantités mises en quarantaine ou retournées, clôture par le responsable qualité | Rappel CLOSED seulement quand tous les sites ont accusé réception | S | UC11 |
| EF-RCL-07 | Annulation à l'aperçu | Rien n'est rappelé ; seul un événement d'audit est conservé | M | UC11 A4 |

## 9. Exigences fonctionnelles – alertes, tableaux de bord, journalisation et ancien outil

Les alertes et la journalisation sont transverses : chaque module les alimente, et les tableaux de bord les restituent à l'administrateur et aux planificateurs.

### 9.1 Alertes proactives (UC5)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-ALR-01 | Génération automatique selon RG-ALR (stock bas, rupture, péremption proche, périmé, retard, qualité, rappel, sécurité), destinataires selon le type et la portée | Chaque type est déclenché par un test automatisé | M | AP |
| EF-ALR-02 | Pas de doublon : une seule alerte ouverte par type et par objet concerné ; elle est mise à jour plutôt que recréée | 10 mouvements sous le seuil → 1 seule alerte ouverte | M | EQ |
| EF-ALR-03 | Centre de notifications par utilisateur : alertes qui le concernent, non lues, accusé de réception | Compteur dans l'en-tête | M | AP |
| EF-ALR-04 | Vue administrateur de toutes les alertes : filtres type, priorité, statut, site, date ; détail avec contexte (site, lot, expédition) et historique | — | M | UC5 |
| EF-ALR-05 | Cycle de vie NEW → ACKNOWLEDGED → RESOLVED → CLOSED ; résolution avec note obligatoire ; transition invalide refusée | Chaque transition auditée, avec son auteur | M | UC5 BR-02 à BR-06 |
| EF-ALR-06 | Les alertes sont évaluées après chaque événement (mouvement, expédition, rappel) et par tâche planifiée : quotidienne pour la péremption, horaire pour les retards | Lot qui atteint J-30 pendant la nuit → alerte le matin | M | EQ |
| EF-ALR-07 | Seuils et paramètres documentés dans le Report.md et modifiables par l'admin (EF-REF-06) | — | M | AP |
| EF-ALR-08 | Affectation d'une alerte à un utilisateur et actions correctives | — | C | UC5 |
| EF-ALR-09 | E-mail de test pour les alertes CRITICAL | Visible dans la boîte de test | C | EQ |

Clore une alerte n'autorise jamais à libérer un lot bloqué, et un rappel ne peut pas être déclenché depuis les alertes (UC5 BR-07, BR-08).

### 9.2 Tableaux de bord (UC8 et SC)

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-DSH-01 | Tableau de bord opérationnel (admin : réseau ; planificateur : sa région) avec les 4 indicateurs de RG-KPI | Valeurs égales à une requête SQL de contrôle sur le jeu de démonstration | M | AP, UC8 |
| EF-DSH-02 | Ruptures et rappels actifs affichés en tête | — | M | UC8 A2 |
| EF-DSH-03 | Filtres région, site, période, produit, avec recalcul | — | S | UC8 A1 |
| EF-DSH-04 | Lecture seule ; état vide ; erreur avec « Réessayer » | Aucune écriture en base | M | UC8 |
| EF-DSH-05 | Tableau de bord sécurité (admin) : utilisateurs actifs, inactifs et verrouillés, événements de sécurité récents, alertes de sécurité ouvertes | Scénario SC n° 4 démontrable | M | SC |
| EF-DSH-06 | Chaque indicateur mène à la liste filtrée correspondante | — | S | EQ |

### 9.3 Journalisation et détection des comportements suspects

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-AUD-01 | Événements de sécurité journalisés : LOGIN\_SUCCESS, LOGIN\_FAILURE, LOGOUT, SESSION\_EXPIRED, ACCOUNT\_LOCKED, PASSWORD\_RESET\_REQUESTED, PASSWORD\_CHANGED, ACCESS\_DENIED | Chaque scénario de test produit l'événement attendu | M | SC |
| EF-AUD-02 | Événements métier sensibles journalisés : USER\_CREATED, USER\_MODIFIED, USER\_DEACTIVATED, USER\_REACTIVATED, ROLE\_CHANGED, STOCK\_ADJUSTED, BATCH\_STATUS\_CHANGED, RECOMMENDATION\_ADJUSTED, QUALITY\_DECISION, RECALL\_TRIGGERED, REFERENCE\_DATA\_CHANGED, SETTING\_CHANGED | — | M | SC, UC2 BR8, PH-03 |
| EF-AUD-03 | Contenu d'une entrée : horodatage UTC, identifiant de l'acteur, action, cible, résultat, adresse IP, identifiant de corrélation, détails ; jamais de mot de passe, jeton, lien d'activation, cookie ni donnée patient | Test qui parcourt journaux et table d'audit après le scénario complet : aucun secret trouvé | M | SC |
| EF-AUD-04 | Journal en ajout seul : aucun endpoint de modification ou de suppression ; consultation admin filtrée ; export CSV | Export : C | M | SC |
| EF-AUD-05 | Force brute : 5 échecs consécutifs sur un compte en 15 min → verrouillage 15 min et alerte SECURITY ; 20 échecs depuis une même adresse IP en 15 min → réponse 429 et alerte | Valeurs configurables ; déverrouillage manuel possible par l'admin | M | SC |
| EF-AUD-06 | Actions interdites en série : 3 refus d'accès pour un même utilisateur en 10 min → alerte SECURITY aux administrateurs | Scénario SC n° 2 répété trois fois → alerte | M | SC |
| EF-AUD-07 | Activité inhabituelle : connexion hors plage horaire, volume anormal de recherches de traçabilité | — | C | SC |

### 9.4 Retrait de l'ancien outil de suivi (UC16)

Le brief ne décrit pas l'ancien outil. Hypothèse de l'équipe, à valider (§17, Q4) : c'est une base historique de mouvements de lots qui alimente deux rapports de conformité, **R1 – registre de distribution des lots** (par lot : sites, dates, quantités) et **R2 – relevé mensuel des produits périmés ou détruits**. Elle est fournie sous forme de tables legacy en lecture seule et de deux requêtes de référence.

| ID | Exigence | Critère d'acceptation | Prio | Origine |
| --- | --- | --- | --- | --- |
| EF-LEG-01 | Inventorier chaque rapport ou processus alimenté par l'ancien outil : consommateur, fréquence, champs | Registre des dépendances versionné dans le dépôt | M | AP |
| EF-LEG-02 | Migrer l'historique vers le nouveau modèle par un script rejouable | Contrôles de comptage et de totaux identiques avant et après | M | AP |
| EF-LEG-03 | Réimplémenter R1 et R2 sur les données du SCCC (endpoint et export CSV) | Accessibles à l'admin et au responsable qualité | M | AP |
| EF-LEG-04 | Prouver la non-régression par des tests de parité : sur le même jeu de données, sortie de l'ancien rapport et du nouveau comparées champ par champ | Tout écart fait échouer la CI | M | AP |
| EF-LEG-05 | Bascule par interrupteur de configuration (`legacy.enabled`), période de double fonctionnement, puis désactivation | Test d'architecture : aucun code de production ne lit encore les tables legacy après la bascule | M | AP |
| EF-LEG-06 | Archiver l'ancienne source en lecture seule et documenter la procédure | Section dédiée dans le Report.md et le journal des changements | S | AP |

## 10. Règles de gestion et algorithmes

Toutes les valeurs chiffrées ci-dessous sont des valeurs par défaut proposées par l'équipe, stockées en paramètres et documentées dans le Report.md, comme le demande le brief.

### 10.1 Stock et lots

| ID | Règle |
| --- | --- |
| RG-01 | **FEFO** : les lots sont alloués par date de péremption croissante. Sont exclus les lots dont le statut n'est pas RELEASED, et ceux dont la durée de vie restante à l'arrivée estimée est inférieure à la durée minimale du produit (30 jours par défaut). Un écart n'est possible qu'avec justification (UC10). |
| RG-02 | **Chaîne du froid** : un produit thermosensible ne voyage qu'avec un mode dont `coldChain` est vrai et n'est stocké que dans un centre avec stockage froid. Aucune dérogation, pour aucun rôle. |
| RG-03 | **Statut affiché d'un lot dans un site**, par priorité décroissante : Rappelé ou En quarantaine → Périmé → Bientôt périmé (≤ 30 jours) → Sous le seuil → En stock. **Disponible = physique − réservé**, jamais négatif ; un lot bloqué a un disponible de 0. |
| RG-04 | Le stock n'est jamais négatif ; un mouvement est atomique ; un ajustement exige un motif ; chaque mouvement enregistre son auteur. |
| RG-05 | Chaque couple site × produit porte un **seuil de réapprovisionnement** et un **niveau cible**. |
| RG-06 | Quantité proposée = max(0, niveau cible − disponible − quantité déjà commandée ou en transit), arrondie au conditionnement du produit. |

### 10.2 Recommandation de transport (RG-REC)

Le brief accepte une règle simple à condition qu'elle soit expliquée. Règle retenue :

1. **Candidats** : les liaisons actives entre le centre source et le site destinataire, une par mode de transport.
2. **Filtre froid** : si une ligne contient un produit thermosensible, seuls les modes frigorifiques restent (RG-02).
3. **Filtre délai** : arrivée estimée = départ + 4 h de préparation + durée de la liaison ; seuls les candidats arrivant avant la date souhaitée restent.
4. **Score** de chaque candidat restant (coût et durée ramenés entre 0 et 1 sur l'ensemble des candidats), le plus petit gagne ; à égalité, le moins cher.
5. **Aucun candidat à l'heure** : le mode conforme le plus rapide est recommandé, avec un avertissement de retard.
6. **Justification enregistrée** : score de chaque candidat, modes écartés et raison, poids utilisés ; elle est affichée au planificateur.

```latex
\text{score} = w_c \cdot \frac{c - c_{min}}{c_{max} - c_{min}} + w_d \cdot \frac{d - d_{min}}{d_{max} - d_{min}}
```

Poids par défaut : w\_c = 0,5 et w\_d = 0,5 ; pour un envoi thermosensible, w\_c = 0,3 et w\_d = 0,7, car chaque heure de transport augmente le risque pour le produit. Si un seul candidat reste, son score vaut 0.

### 10.3 Seuils et destinataires des alertes (RG-ALR)

| Type | Déclenchement | Priorité | Destinataires | Fin automatique |
| --- | --- | --- | --- | --- |
| LOW\_STOCK | Disponible < seuil du couple site × produit | MEDIUM | Pharmacien du site, planificateur de la région | Disponible ≥ seuil |
| STOCK\_OUT | Disponible = 0 | CRITICAL | Idem + administrateurs | Disponible > 0 |
| NEAR\_EXPIRY | Lot en stock, péremption ≤ 30 jours (HIGH si ≤ 7 jours) | MEDIUM ou HIGH | Pharmacien du site, ou planificateur si le site est un centre | Lot épuisé ou périmé |
| EXPIRED | Péremption dépassée avec stock > 0 : lot bloqué dans ce site | HIGH | Pharmacien du site, responsable qualité | Quantité sortie (destruction ou retour) |
| DELAY | Arrivée estimée après la date souhaitée, ou départ non effectué à la date prévue | HIGH | Planificateur, pharmacien destinataire | Livraison |
| DELIVERY\_CHANGED | Recommandation ajustée (option) | LOW | Pharmacien destinataire | Lecture |
| QUALITY\_ISSUE | Décision de quarantaine | HIGH | Pharmaciens et planificateurs des sites concernés | Clôture du problème |
| RECALL | Rappel confirmé | CRITICAL | Pharmaciens des sites affectés, planificateurs, administrateurs | Clôture du rappel |
| SECURITY | EF-AUD-05 ou EF-AUD-06 | HIGH | Administrateurs | Manuelle |

### 10.4 Indicateurs du tableau de bord (RG-KPI)

| Indicateur | Calcul | Pourquoi cet indicateur |
| --- | --- | --- |
| Produits sous le seuil | Nombre de couples site × produit dont le disponible est sous le seuil | Anticipe les ruptures : c'est le cœur du réapprovisionnement juste à temps |
| Lots proches de péremption | Nombre de lots en stock périmant dans 30 jours ou moins, et unités concernées | Mesure le gaspillage évitable et pilote le FEFO |
| Expéditions en cours et en retard | Expéditions PLANNED ou IN\_TRANSIT, dont celles dont l'arrivée estimée dépasse la date souhaitée | Niveau de service rendu aux sites |
| Alertes ouvertes et rappels actifs | Alertes NEW ou ACKNOWLEDGED par priorité ; rappels ACTIVE | Réactivité qualité et sécurité des patients |

### 10.5 Cycles de vie

| Objet | États et transitions autorisées |
| --- | --- |
| Commande | SUBMITTED (exceptionnelle) ou CREATED (automatique ou manuelle) → VALIDATED → PLANNED → SHIPPED → DELIVERED ; REJECTED depuis SUBMITTED ou CREATED ; CANCELLED avant SHIPPED |
| Expédition | PLANNED → IN\_TRANSIT → DELIVERED ; CANCELLED depuis PLANNED ; INCIDENT depuis PLANNED ou IN\_TRANSIT |
| Recommandation | PROPOSED → VALIDATED ou REJECTED ; ajustement : la version courante passe SUPERSEDED, la nouvelle est ADJUSTED puis VALIDATED ou REJECTED |
| Lot | RELEASED → QUARANTINED → RELEASED ou RECALLED ; RELEASED → RECALLED ; RELEASED → EXPIRED (tâche quotidienne) |
| Alerte | NEW → ACKNOWLEDGED → RESOLVED → CLOSED |
| Problème qualité | OPEN → INVESTIGATING → QUARANTINE ou MONITORING → CLOSED |
| Rappel | IN\_PROGRESS → ACTIVE ou ACTIVE\_PARTIAL → CLOSED |
| Utilisateur | PENDING → ACTIVE ↔ INACTIVE ; verrouillage temporaire porté par `lockedUntil`, sans changer le statut |

## 11. Modèle de données de référence

Le modèle part du diagramme de classes ISM et le complète là où les cas d'utilisation l'exigent ; chaque ajout ou renommage est justifié dans le journal des changements (annexe A). Toutes les entités modifiables portent un identifiant technique, des dates de création et de modification, et un numéro de version pour le verrouillage optimiste.

### 11.1 Entités

| Entité | Attributs principaux | Relations | Origine |
| --- | --- | --- | --- |
| Region | code, nom, pays | contient des sites ; a un centre principal | EQ (DCL-03) |
| Site (abstraite) | code, nom, adresse, code postal, pays, type, actif | appartient à une région ; spécialisée en DistributionCenter et ClientSite | ISM |
| DistributionCenter | capacité (palettes), stockage froid | hérite de Site | ISM |
| ClientSite | type client : PHARMACY, HOSPITAL, ONLINE | hérite de Site | ISM |
| User | nom, prénom, e-mail (unique), empreinte du mot de passe, téléphone facultatif, rôle, statut, échecs consécutifs, verrouillé jusqu'à, dernière connexion | 0..1 site, 0..1 région, 0..1 fournisseur selon RG-USR-02 | ISM + SC |
| AccountToken | empreinte du jeton, type (ACTIVATION, RESET), expiration, date d'utilisation | appartient à un utilisateur | EQ (SEC-20) |
| Supplier | nom, code officiel, pays, actif | livre des lots ; représenté par des PARTNER | ISM |
| Product | nom, code officiel (CIP/GTIN), thermosensible, températures min et max, durée de vie minimale à la livraison, conditionnement | a des lots | ISM + EQ |
| Batch | numéro de lot, date de péremption, statut | 1 produit, 1 fournisseur | ISM |
| Stock | seuil de réapprovisionnement, niveau cible | 1 site × 1 produit ; contient des StockItem | ISM (DCL-04) |
| StockItem | quantité physique, quantité réservée, dernière mise à jour | 1 Stock × 1 lot | EQ (DCL-04), UC10, UC15 |
| StockMovement | type (IN, OUT, ADJUSTMENT, RESERVATION, RELEASE), quantité, motif, auteur, date, référence | 1 StockItem ; 0..1 expédition ou commande | EQ (DCL-06) |
| Order | numéro, type (AUTOMATIC, EXCEPTIONAL, MANUAL, SUPPLIER\_PURCHASE), date souhaitée, urgence, motif, statut | origine : centre ou fournisseur ; destination : site ; créée par un utilisateur ou le système | ISM (DCL-11) |
| OrderLine | quantité demandée, quantité servie | 1 commande × 1 produit | ISM |
| TransportMode | type, libellé, frigorifique, CO2 par km (option) | — | ISM |
| TransportLane | coût (EUR), durée (h), distance (km), active | centre source × site destinataire × mode | EQ (DCL-10) |
| Recommendation | version, statut, coût et arrivée estimés, froid conforme, FEFO respecté, justification calculée, justification du planificateur | 1 commande ; mode et centre suggérés ; version précédente ; revue par un utilisateur | ISM + UC10 |
| Shipment | numéro, date de départ, arrivée estimée et réelle, coût, statut | 1 commande, 1 recommandation, 1 mode, centre source, site destinataire | ISM |
| ShipmentLine | quantité | 1 expédition × 1 lot | EQ (DCL-05) |
| Alert | type, priorité, statut, message, clé de dédoublonnage, dates | 0..1 site, lot, expédition, stock, rappel ; destinataires | ISM |
| AlertRecipient | lu le, accusé le | 1 alerte × 1 utilisateur | ISM (« notifies ») |
| QualityIssue | type, gravité, description, date de détection, statut, décision, commentaire | 1 lot, 0..1 site, déclaré et traité par des utilisateurs | UC12 |
| CorrectiveAction | type, description, date, statut | 1 problème qualité | UC12 |
| Recall | numéro, motif, référence qualité, statut, écart de traçabilité accepté, dates | 1 lot, 0..1 problème qualité, déclenché par 1 utilisateur | ISM |
| RecallSiteNotice | quantité au déclenchement, statut de remise, nombre de relances, accusé le | 1 rappel × 1 site | EQ (UC11) |
| AuditEvent | date UTC, catégorie (SECURITY, BUSINESS), action, acteur, type et identifiant de la cible, résultat, IP, corrélation, détails sans secret | ajout seul | ISM AuditLog + SC (DCL-12) |
| AppSetting | clé, valeur, description | — | EQ (EF-REF-06) |
| Legacy\* | tables de l'ancien outil, en lecture seule | — | EQ (EF-LEG) |

### 11.2 Énumérations harmonisées

| Énumération | Valeurs |
| --- | --- |
| Role | ADMIN, REGIONAL\_PLANNER, PHARMACIST, QUALITY\_OFFICER, PARTNER |
| UserStatus | PENDING, ACTIVE, INACTIVE |
| SiteType | DISTRIBUTION\_CENTER, PHARMACY, HOSPITAL, ONLINE |
| TransportType | REFRIGERATED\_TRUCK, TEMP\_CONTROLLED\_AIR, STANDARD\_TRUCK, SPECIALIZED\_COURIER |
| BatchStatus | RELEASED, QUARANTINED, RECALLED, EXPIRED |
| OrderType | AUTOMATIC, EXCEPTIONAL, MANUAL, SUPPLIER\_PURCHASE |
| OrderStatus | SUBMITTED, CREATED, VALIDATED, PLANNED, SHIPPED, DELIVERED, REJECTED, CANCELLED |
| ShipmentStatus | PLANNED, IN\_TRANSIT, DELIVERED, CANCELLED, INCIDENT |
| RecoStatus | PROPOSED, ADJUSTED, VALIDATED, REJECTED, SUPERSEDED |
| AlertType | LOW\_STOCK, STOCK\_OUT, NEAR\_EXPIRY, EXPIRED, DELAY, DELIVERY\_CHANGED, QUALITY\_ISSUE, RECALL, SECURITY, TEMPERATURE (option) |
| AlertPriority | LOW, MEDIUM, HIGH, CRITICAL |
| AlertStatus | NEW, ACKNOWLEDGED, RESOLVED, CLOSED |
| QualityIssueStatus | OPEN, INVESTIGATING, QUARANTINE, MONITORING, CLOSED |
| Severity | LOW, MEDIUM, HIGH, CRITICAL |
| RecallStatus | IN\_PROGRESS, ACTIVE, ACTIVE\_PARTIAL, CLOSED |
| MovementType | IN, OUT, ADJUSTMENT, RESERVATION, RELEASE |

Les énumérations sont stockées en texte (`EnumType.STRING`), jamais en ordinal, pour que l'ajout d'une valeur ne corrompe pas les données existantes.

## 12. Exigences de sécurité (Secure Coding)

La sécurité est conçue dès le départ (S2 : « la sécurité dès la conception plutôt que l'ajout de protections à la fin ») : chaque exigence ci-dessous a une mise en œuvre attendue et une vérification automatisée ou manuelle.

### 12.1 Exigences

| ID | Exigence | Mise en œuvre attendue | Vérification |
| --- | --- | --- | --- |
| SEC-01 | Mots de passe stockés sous forme dérivée, sel individuel, jamais en clair ni réversibles | `PasswordEncoder` de Spring Security : Argon2id, ou bcrypt de coût 12 minimum ; encodeur délégant pour pouvoir migrer | Test : deux comptes au même mot de passe ont des empreintes différentes |
| SEC-02 | Sessions protégées | Session serveur, cookie HttpOnly, Secure, SameSite=Strict ; nouvel identifiant à la connexion (anti-fixation) ; invalidation à la déconnexion et à la désactivation | Tests MockMvc et manuel dans le navigateur |
| SEC-03 | Requêtes modifiantes protégées contre la falsification | Protection CSRF de Spring Security active ; CORS limité à l'origine du frontend | POST sans jeton CSRF → 403 |
| SEC-04 | Contrôle d'accès côté serveur, refus par défaut | Règles par endpoint et `@PreAuthorize` sur les services ; filtre de portée dans chaque service | Test paramétré rôle × endpoint couvrant toute la matrice §3.2 |
| SEC-05 | Pas d'accès direct à un objet hors portée (IDOR) | Chaque identifiant reçu est vérifié contre la portée de l'utilisateur ; ressource hors portée → 404 | Pharmacien A sur le stock du site B → 404 et ACCESS\_DENIED |
| SEC-06 | Entrées validées à l'entrée de l'API | Bean Validation sur tous les DTO (longueurs, formats, bornes, énumérations) ; champs inconnus refusés ; aucune entité JPA exposée (anti affectation de masse) | Champs vides, trop longs, mal formés → 400, rien d'enregistré |
| SEC-07 | Aucune injection | Requêtes paramétrées uniquement (Spring Data, JPQL avec paramètres) ; tri et filtres dynamiques par liste blanche ; aucune concaténation SQL | Test d'injection sur les champs de recherche ; revue de code |
| SEC-08 | Erreurs utiles sans fuite | `@RestControllerAdvice` central, réponses ProblemDetail (RFC 9457) avec identifiant de corrélation ; jamais de stack trace, message SQL ou nom de classe | Erreur 500 provoquée : corps sans trace |
| SEC-09 | Pas d'énumération de comptes | Même message et temps de réponse comparable pour compte inconnu ou mot de passe faux (calcul d'une empreinte factice) ; même réponse à une demande de réinitialisation | Test des réponses de connexion |
| SEC-10 | Limitation et verrouillage | EF-AUD-05 et EF-AUD-06 ; réponse 429 avec en-tête Retry-After | Scénario SC n° 3 |
| SEC-11 | Aucun secret dans le dépôt | Configuration par variables d'environnement ; `.env` ignoré par Git, `.env.example` fourni ; profils dev, test, demo | gitleaks en CI et en pre-commit |
| SEC-12 | En-têtes de sécurité | CSP stricte pour le frontend, X-Content-Type-Options, X-Frame-Options DENY, Referrer-Policy ; HSTS si HTTPS | Contrôle des en-têtes de réponse |
| SEC-13 | Chiffrement du transport en déploiement | HTTPS via proxy inverse ; cookies Secure | Manuel |
| SEC-14 | Journaux sûrs | Aucun secret (EF-AUD-03) ; retours à la ligne neutralisés contre l'injection de journaux ; format structuré | Test sur le contenu des journaux |
| SEC-15 | Dépendances saines | Versions gérées par Spring Boot ; OWASP Dependency-Check ou Dependabot | Aucune vulnérabilité critique non traitée au rendu |
| SEC-16 | Analyse statique | SpotBugs avec FindSecBugs (ou SonarCloud) en CI | Aucun problème bloquant au rendu |
| SEC-17 | Frontend sûr | Aucun jeton dans le localStorage ; échappement par défaut, pas d'injection HTML brute ; aucune donnée sensible dans l'URL | Revue de code |
| SEC-18 | Surface d'administration réduite | Seul `/actuator/health` exposé ; autres endpoints Actuator désactivés ou réservés à l'admin | Test d'accès anonyme |
| SEC-19 | Moindre privilège en base | Compte applicatif sans droit de modifier le schéma ; migrations avec un compte distinct | Configuration Docker |
| SEC-20 | Liens d'activation et de réinitialisation robustes | Jeton aléatoire d'au moins 128 bits (SecureRandom), stocké sous forme d'empreinte, usage unique, expiration | Test de réutilisation et d'expiration |
| SEC-21 | Données de test fictives | Comptes, sites, lots et adresses IP fictifs (plages de documentation, par ex. 192.0.2.0/24) | Revue du jeu de données |

### 12.2 Tests de sécurité à livrer

Les six premiers tests sont exigés par S2 §5 ; les autres couvrent les risques propres à une application web. Tous sont automatisés (JUnit + MockMvc) et exécutés en CI.

| Test | Résultat attendu |
| --- | --- |
| Mot de passe incorrect | 401, message générique, LOGIN\_FAILURE journalisé |
| Un utilisateur tente de modifier son propre rôle | Refus, rôle inchangé, ACCESS\_DENIED journalisé |
| Contrôle d'accès sur chaque fonction sensible | 403 ou 404 conformément à la matrice §3.2 |
| Les messages d'erreur ne révèlent pas l'existence d'un compte | Réponses identiques pour compte inconnu et mot de passe faux |
| Les journaux ne contiennent ni mot de passe ni secret | Recherche des valeurs de test dans les journaux et la table d'audit : aucune trouvée |
| Champs vides, trop longs ou mal formés | 400 ProblemDetail, rien d'enregistré |
| 5 mauvais mots de passe d'affilée | Compte verrouillé 15 min, alerte SECURITY |
| Accès à un objet d'une autre portée (IDOR) | 404, ACCESS\_DENIED journalisé |
| Requête modifiante sans jeton CSRF | 403 |
| Injection SQL dans un filtre de recherche | Aucune donnée supplémentaire, aucune erreur SQL renvoyée |
| Réutilisation de la session après déconnexion | 401 |
| Erreur interne provoquée | 500 ProblemDetail sans stack trace |
| Rappel déclenché par un pharmacien | 403 |

## 13. Exigences non fonctionnelles et conformité

Les critères de qualité suivent ceux qui distinguent un projet selon S1 §6 (Clean Code, documentation, scalabilité, performance, interface, architecture, patterns, installation facile), plus les obligations RGPD et de distribution pharmaceutique.

### 13.1 Qualité de service

| ID | Exigence | Cible |
| --- | --- | --- |
| ENF-01 | Performance des listes et recherches | Moins de 2 s au 95e centile sur le jeu de démonstration ; tableau de bord en moins de 3 s |
| ENF-02 | Pagination côté serveur de toute liste | Taille de page par défaut 20, maximum 100 |
| ENF-03 | Scalabilité | API sans état métier en mémoire, sessions externalisables (Spring Session JDBC) ; index sur numéro de lot, site, péremption, statut ; pas de requêtes N+1 |
| ENF-04 | Cohérence des données | Transaction pour toute opération multi-tables ; verrouillage optimiste sur StockItem, Order, Shipment, Recommendation, User |
| ENF-05 | Ergonomie | Menu adapté au rôle, fil d'Ariane, confirmation des actions destructives, « Quitter sans enregistrer ? » sur les formulaires modifiés |
| ENF-06 | Mobilité | Frontend utilisable dès 360 px de large (pharmaciens et livreurs en déplacement) |
| ENF-07 | Accessibilité | Libellé lié à chaque champ, statut jamais signalé par la seule couleur, navigation au clavier, contraste conforme WCAG AA ; thème à contraste élevé (S) |
| ENF-08 | Internationalisation | Textes externalisés dès le départ ; interface livrée en anglais (langue du cours AP) ; français en plus si le temps le permet |
| ENF-09 | Maintenabilité | Clean Code, S.O.L.I.D., architecture en couches, paquets par domaine ; chaque principe non appliqué est justifié dans le Report.md |
| ENF-10 | Testabilité | Au moins 70 % de lignes couvertes dans la couche service (JaCoCo) ; tous les tests verts en CI |
| ENF-11 | Installation | `docker compose up` démarre base, API, frontend et boîte mail de test, avec les données de démonstration, en moins de 5 min sur une machine vierge |
| ENF-12 | Observabilité | Journaux structurés avec identifiant de corrélation ; `/actuator/health` |

### 13.2 RGPD

| ID | Exigence |
| --- | --- |
| RGPD-01 | Minimisation : données professionnelles seulement (nom, prénom, e-mail et téléphone professionnels) ; aucune date de naissance, adresse personnelle ni donnée patient. |
| RGPD-02 | Finalité : ces données servent uniquement à gérer les accès et à tracer les manipulations de lots ; la finalité est rappelée dans l'e-mail d'activation. |
| RGPD-03 | Conservation : comptes désactivés, jamais supprimés, pour la traçabilité pharmaceutique ; durée de conservation paramétrable, puis anonymisation (C). Durée de conservation des journaux définie et justifiée dans le Report.md. |
| RGPD-04 | Transferts entre pays : les 5 pays servis ne sont pas nommés par le brief. Si l'un est hors de l'Espace économique européen, documenter la justification du transfert (§17, Q6). |
| RGPD-05 | Droit d'accès : chaque utilisateur consulte les données de son profil. |

### 13.3 Distribution pharmaceutique

| ID | Exigence |
| --- | --- |
| PH-01 | Traçabilité complète : numéro de lot sur chaque mouvement et chaque ligne d'expédition, de la réception au site de délivrance. |
| PH-02 | Un lot rappelé, en quarantaine ou périmé n'est ni délivrable ni expédiable. |
| PH-03 | Savoir qui a manipulé chaque lot : auteur sur chaque mouvement, comptes jamais supprimés. |
| PH-04 | Chaîne du froid : modes et centres compatibles obligatoires (RG-02) ; relevés de température documentés si l'option est réalisée. |

## 14. Contraintes techniques et environnement de développement

Le backend Spring Boot en couches est imposé ; tout le reste est libre à condition d'être justifié. Les choix ci-dessous sont des propositions à valider en sprint 0, chacune consignée dans une fiche de décision d'architecture (ADR) du dépôt.

### 14.1 Contraintes imposées

| ID | Contrainte | Origine |
| --- | --- | --- |
| CT-01 | Backend Spring Boot, API REST, couches contrôleur → service → repository, règles métier hors des contrôleurs | AP |
| CT-02 | Ressources au pluriel (`/api/v1/batches`, `/api/v1/shipments`), verbes HTTP corrects, codes de statut significatifs (200, 201 avec Location, 204, 400, 401, 403, 404, 409, 422, 429) | AP |
| CT-03 | Gestion d'erreurs centralisée, exceptions métier personnalisées, validation à l'entrée, aucune stack trace renvoyée | AP, SC |
| CT-04 | Langage Java ; Java 21, Spring Boot 4.2.0 et Maven Wrapper (état du dépôt) | SC, S4 |
| CT-05 | Frontend libre, qui consomme l'API | AP |
| CT-06 | Données fictives uniquement ; méthode d'initialisation rapide de la base | AP §8.3, SC |
| CT-07 | Dépôt accessible à l'enseignant à tout moment (contrôles aléatoires) | AP |
| CT-08 | IA interdite pour générer le code du projet (contrôleurs, services, repositories, entités, logique métier) ; autorisée pour les données fictives, l'analyse de journaux et le débogage, le HTML/CSS/JavaScript/TypeScript, les scénarios et cas de test (le code des tests reste écrit par l'équipe) | AP §4 |
| CT-09 | Git ; jamais de vrai mot de passe, clé d'API ou donnée personnelle dans le dépôt | SC |
| CT-10 | Report.md, vidéo et soutenance AP en anglais | AP §2 |

### 14.2 Choix techniques proposés

| Domaine | Choix proposé | Justification |
| --- | --- | --- |
| Base de données | PostgreSQL 16 | Transactions et contraintes d'intégrité nécessaires à la traçabilité ; image Docker officielle ; utilisable avec Testcontainers ; SQLite gère mal les écritures concurrentes |
| Persistance | Spring Data JPA, migrations Flyway (schéma + données de démonstration) | Initialisation reproductible exigée par AP §8.3 |
| Sécurité | Spring Security, session serveur et CSRF ; Argon2id ou bcrypt | Sessions révocables immédiatement (déconnexion, désactivation) ; pas de jeton stocké côté navigateur |
| Contrat d'API | DTO en records Java, Bean Validation, mapping explicite (ou MapStruct) ; OpenAPI via springdoc, version compatible Boot 4 à vérifier | Sépare entités et API ; contrat partagé avec le frontend |
| Frontend | React + TypeScript + Vite, React Router, TanStack Query, bibliothèque de composants (MUI ou shadcn/ui), i18next | Typage, écosystème connu ; l'IA y est autorisée, ce qui accélère l'interface |
| E-mails de test | Mailpit en conteneur | Activation et réinitialisation démontrables sans vrai serveur de messagerie |
| Tâches planifiées | `@Scheduled` de Spring | Suffisant pour péremption et retards à cette échelle |
| Fraîcheur des écrans | Rafraîchissement périodique (30 s) ou Server-Sent Events pour les alertes | Vue « toujours à jour » sans la complexité des WebSockets |
| Tests | JUnit 5, Mockito, AssertJ, Spring Boot Test + MockMvc, Testcontainers PostgreSQL, ArchUnit, JaCoCo | Pyramide de tests ; sécurité et architecture testées automatiquement |
| Qualité et sécurité du code | Checkstyle ou Spotless, SpotBugs + FindSecBugs, OWASP Dependency-Check ou Dependabot, gitleaks | Exigences SEC-11, SEC-15, SEC-16 |
| Intégration continue | GitHub Actions : compilation, tests, couverture, analyses, construction des images | Contrôle continu ; démontre une approche DevOps |
| Conteneurs | Dockerfiles multi-étapes, `docker compose` (db, api, web, mailpit) | Installation en une commande (S1 §6, critère 10) |

### 14.3 Architecture cible

*[Schéma : architecture cible · 4 couches, 4 services transverses — voir la version en ligne du document](https://claude.ai/artifact/DaQvfcSaTFMf5B9T4uvot5)*

Une requête traverse toujours les quatre couches dans l'ordre ; les contrôleurs ne font que valider et traduire, et toute règle métier, y compris la portée de l'utilisateur, est appliquée dans les services.

Organisation des paquets du backend, par domaine, chacun découpé en `controller`, `service`, `repository`, `dto`, `domain` :

```
supplychain.server
├── common        exceptions, gestionnaire ProblemDetail, pagination, corrélation
├── security      configuration, authentification, autorisation, portée, verrouillage
├── user
├── referencedata régions, sites, produits, lots, fournisseurs, transport
├── stock
├── order
├── replenishment
├── shipment
├── recommendation
├── traceability
├── quality
├── recall
├── alert
├── dashboard
├── audit
└── legacy
```

Correspondance avec les composants demandés par S2 : User → `user` ; AuthenticationService et AuthorizationService → `security` ; AuditLog → `audit` ; AlertService → `alert` ; interface → frontend et contrôleurs.

### 14.4 Environnement de développement

- **Outils** : JDK 21 (Temurin), IntelliJ IDEA ou VS Code, Docker Desktop, Node.js LTS, Git, Bruno ou Postman (collection versionnée dans le dépôt).
- **Structure du dépôt** : `Server/` (existant), `Client/` (à créer), `docs/` (cahier des charges, ADR, diagrammes, journal des changements, registre des dépendances legacy), `infra/` (compose), `Report.md`, `README.md`, `.env.example`.
- **Profils Spring** : `dev` (compose local), `test` (Testcontainers), `demo` (données de soutenance).
- **Branches** : `main` protégée ; branches `feature/<id>-<sujet>` ; fusion par pull request avec une relecture et la CI au vert ; messages de commit au format Conventional Commits ; une étiquette Git par sprint.
- **Définition de « terminé »** : code relu, tests unitaires et d'intégration verts, contrôle d'accès testé, OpenAPI à jour, aucune alerte bloquante des analyses, fonctionnalité démontrable depuis le frontend.

## 15. Méthode de travail, équipe et planning

L'équipe travaille en Scrum léger, par sprints d'une semaine, avec un gel des fonctionnalités le 17 janvier 2027 pour laisser trois jours au Report.md, à la vidéo et au rendu du 20 janvier à 23:59.

### 15.1 Méthode

- Backlog dans GitHub Projects : une carte par exigence (EF, SEC, ENF), avec son identifiant et sa priorité.
- Revue et démonstration interne en fin de sprint ; les exigences M passent avant toute option.
- Un sujet de rétrospective par sprint, noté pour la partie « retour d'expérience » du Report.md (S1 §8.2).
- Chaque décision structurante est consignée en ADR ; chaque écart à la conception ISM, dans le journal des changements.

### 15.2 Organisation de l'équipe

S2 impose 4 à 5 étudiants et S1 au plus 6 : l'équipe doit donc compter 4 ou 5 membres. Chacun code du backend et possède un domaine de bout en bout, car chacun devra l'expliquer seul en soutenance.

| Rôle | Domaines possédés | Responsabilités transverses |
| --- | --- | --- |
| R1 – Chef de projet et architecte | `common`, `referencedata`, `legacy` | CI, Docker, ADR, intégration, Report.md |
| R2 – Responsable sécurité | `security`, `user`, `audit` | Tests de sécurité, revue SEC des PR, compte rendu SC |
| R3 – Développeur stock | `stock`, `order`, `replenishment` | Jeu de données fictif, tests de concurrence |
| R4 – Développeur logistique | `shipment`, `recommendation`, `alert` | Documentation de RG-REC et RG-ALR |
| R5 – Développeur frontend et qualité | Frontend, `traceability`, `quality`, `recall` | UX et accessibilité, vidéo |

Avec 4 membres, R5 répartit `traceability`, `quality` et `recall` entre R3 et R4 et garde le frontend.

### 15.3 Planning

*[Schéma : planning · 5 sprints, gel et rendu — voir la version en ligne du document](https://claude.ai/artifact/DaQvfcSaTFMf5B9T4uvot5)*

Le sprint 0 valide ce cahier des charges, les questions du §17 et le squelette technique ; les options bonus n'entrent qu'au sprint 4, une fois toutes les exigences M recettées.

Jalons externes : rendu AP le 20 janvier 2027 à 23:59 ; soutenance AP en séance 8 (date publiée sur Moodle) ; date limite et soutenance SC « dernier jour » à confirmer (§17, Q1).

## 16. Livrables, démonstration et recette

Les deux cours attendent des livrables différents à partir du même code : le Report.md et la vidéo pour AP, le compte rendu technique et la soutenance collective pour SC.

### 16.1 Livrables Advanced Programming (S1 §8, dépôt Moodle avant le 20 janvier 2027 à 23:59)

| Livrable | Contenu exigé |
| --- | --- |
| Report.md dans le dépôt | a) lien vers les dépôts ; b) URL de la solution déployée, s'il y en a une ; c) diagramme d'architecture détaillé ; d) comment les attentes sont remplies, quels principes S.O.L.I.D. sont appliqués et où, lesquels ne le sont pas et pourquoi ; e) journal des changements de conception ; f) identifiants de test ; g) section README : installation, initialisation, lancement, fonctionnalités non réalisées ; h) lien vers la vidéo ; i) retour d'expérience |
| Retour d'expérience (S1 §8.2) | Partie la plus difficile, ce qu'on referait autrement, trois apprentissages, ressenti sur le fait de réaliser la conception d'autrui, ce qui a marché ou non dans le cours |
| Initialisation de la base | Script SQL ou méthode équivalente (migrations Flyway), données fictives uniquement |
| Vidéo de 10 min maximum | Présentation technique (modules, paquets, structure), démonstration des fonctionnalités, réponse à « qu'est-ce qui rend notre solution unique, originale et créative ? » |
| Soutenance (séance 8) | Chaque membre explique seul le code et les choix de l'équipe devant le jury |

### 16.2 Livrables Secure Coding (S2)

| Livrable | Contenu exigé |
| --- | --- |
| Code source | Complet, organisé, commenté, avec instructions d'installation et d'exécution |
| README | Contexte, prérequis, installation, lancement, fonctionnalités |
| Compte rendu technique | Besoin, architecture, choix techniques, fonctionnalités, mesures de sécurité, tests, résultats, limites ; noms et prénoms de tous les membres ; relu par tous ; déposé sur Moodle par un seul étudiant désigné |
| Captures d'écran et données fictives | Permettent de reproduire la démonstration |
| Soutenance orale | 30 min par groupe, environ 5 min par étudiant questions comprises : problème, architecture, démonstration, mesures de Secure Coding et tests, limites et améliorations |

### 16.3 Scénario de démonstration de bout en bout

1. L'administrateur crée un compte pharmacien ; l'e-mail d'activation arrive dans la boîte de test ; le pharmacien choisit son mot de passe.
2. Le pharmacien consulte le stock de son site, trié en FEFO, et enregistre une délivrance ; le stock passe sous le seuil : alerte LOW\_STOCK et proposition de réapprovisionnement.
3. Le pharmacien tente d'ouvrir une page d'administration puis le stock d'un autre site : refus, événements ACCESS\_DENIED journalisés (scénario SC n° 2).
4. Cinq mots de passe faux sur un compte : verrouillage et alerte de sécurité (scénario SC n° 3).
5. Le planificateur valide la proposition, planifie l'expédition : lots en FEFO, mode recommandé avec sa justification ; un camion standard choisi pour un vaccin est refusé ; ajustement justifié de la recommandation.
6. Le pharmacien voit la livraison entrante ; à la livraison, son stock augmente lot par lot.
7. Le partenaire fournisseur ne voit que ses commandes ; l'accès à une autre commande renvoie un message non divulgatif.
8. Le responsable qualité déclare un problème critique, prévisualise les sites touchés, confirme le rappel : alertes envoyées, lot bloqué dans toutes les vues.
9. L'administrateur consulte le tableau de bord opérationnel, le tableau de bord sécurité et le journal d'audit (scénario SC n° 4).
10. Les rapports de conformité R1 et R2 sont produits par le SCCC et les tests de parité avec l'ancien outil sont au vert.

### 16.4 Critères de recette avant rendu

- [ ] Toutes les exigences M démontrées par le scénario 16.3
- [ ] Les 3 options complètes, ou retirées de la vidéo et du Report.md si incomplètes
- [ ] Les 13 tests de sécurité du §12.2 automatisés et verts en CI
- [ ] Couverture de la couche service d'au moins 70 %
- [ ] `docker compose up` testé sur une machine vierge
- [ ] gitleaks, SpotBugs et l'analyse des dépendances sans problème bloquant
- [ ] Report.md complet (points a à i) et journal des changements à jour
- [ ] Vidéo de 10 min maximum en ligne, lien dans le Report.md
- [ ] Compte rendu SC relu par tous et déposé par l'étudiant désigné
- [ ] Chaque membre a répété l'explication de son domaine et d'un domaine voisin

## 17. Risques, hypothèses et points à valider

Neuf questions doivent être posées aux enseignants pendant le sprint 0 ; les deux plus urgentes (Q1 et Q2) conditionnent la composition de l'équipe et la validité du sujet SC.

### 17.1 Points à valider

| N° | Question | Destinataire | Hypothèse en attendant |
| --- | --- | --- | --- |
| Q1 | Le SCCC peut-il être présenté comme « sujet propre » en Secure Coding, en couvrant tout CyberShield ? Quelle est la date limite du rendu SC ? | Enseignant SC | Oui ; rendu au plus tard le 20 janvier 2027 |
| Q2 | Taille d'équipe : 4 à 5 (SC) contre 6 au plus (AP) | Les deux | Équipe de 4 ou 5 |
| Q3 | Langue du compte rendu SC | Enseignant SC | Français ; Report.md AP en anglais |
| Q4 | Nature de l'ancien outil de suivi et des rapports qui en dépendent | J. Augustin | Modèle décrit en §9.4 (deux rapports R1 et R2) |
| Q5 | L'accès partenaire (UC6) compte-t-il comme option bonus ? | J. Augustin | Non : il est obligatoire, les 3 options sont celles du §2.3 |
| Q6 | Quels sont les 5 pays servis ? L'un est-il hors de l'Espace économique européen ? | J. Augustin | 5 pays de l'Union européenne, aucun transfert à justifier |
| Q7 | UC1 Manage Replenishment n'a pas été spécifié par ISM : l'équipe peut-elle le compléter elle-même ? | J.-C. Huet | Oui, avec EF-REP-01 et 02, tracé dans le journal |
| Q8 | Un déploiement en ligne est-il attendu ou seulement apprécié ? | J. Augustin | Apprécié : livraison locale par Docker, déploiement en option |
| Q9 | Les bibliothèques choisies sont-elles compatibles avec Spring Boot 4.2.0 ? | Équipe (sprint 0) | Preuve par un squelette qui compile ; sinon repli sur la dernière version 3.x |

### 17.2 Risques

| Risque | Probabilité | Impact | Parade |
| --- | --- | --- | --- |
| Capacité réduite pendant les fêtes (sprint 2) | Haute | Moyen | Sprint 2 limité au stock et aux commandes ; travail en binômes asynchrones |
| Dispersion sur les options au détriment des exigences M | Moyenne | Haut | Options seulement en sprint 4, si toutes les M sont recettées |
| Sécurité ajoutée en fin de projet | Moyenne | Haut | Spring Security et audit dès le sprint 1 ; revue SEC obligatoire sur chaque PR |
| Non-respect de la règle IA d'AP (code métier généré) | Faible | Très haut | Règle rappelée en ADR ; chaque membre écrit et explique son code |
| Incohérences entre livrables ISM | Certaine | Moyen | Harmonisation faite au §11 et en annexe A ; toute nouvelle divergence va au journal |
| Bibliothèques pas encore compatibles avec Spring Boot 4.2.0 | Moyenne | Moyen | Validation en sprint 0 (Q9) |
| Intégration tardive du frontend | Moyenne | Haut | Contrat OpenAPI généré dès le sprint 1 ; un écran livré avec chaque fonctionnalité |
| Un membre ne maîtrise pas le code d'un autre domaine | Moyenne | Haut | Relectures croisées ; répétition des explications avant les soutenances |

## Annexe A – Journal initial des changements de conception

Ce journal ouvre le livrable « design change log » exigé par S1 §8.1 e : il recense les écarts déjà décidés par rapport aux livrables ISM. Il sera tenu à jour dans `docs/design-change-log.md` puis repris en anglais dans le Report.md.

| ID | Élément ISM | Changement | Raison |
| --- | --- | --- | --- |
| DCL-01 | Numérotation des cas d'utilisation | Numérotation du diagramme de séance (UC1 à UC15) seule retenue ; celle du dossier « UC diagram » (UC1 à UC16) et le fichier « 1 – View dashboard » sont alignés dessus | Trois numérotations coexistaient ; la liste d'affectation suit celle du diagramme de séance |
| DCL-02 | Énumération Role | ADMIN, REGIONAL\_PLANNER, PHARMACIST, QUALITY\_OFFICER, PARTNER | QUALITY et QUALITY\_OFFICER, SUPPLIER et PARTNER étaient mélangés selon les UC |
| DCL-03 | Rattachement User → Site | Planificateur rattaché à une région ; ajout de l'entité Region | UC7, UC10 et UC13 raisonnent par région, absente du diagramme de classes |
| DCL-04 | Stock et Batch | Stock (site × produit, seuils) + StockItem (lot, quantités physique et réservée) ; la quantité quitte Batch | Un lot est réparti sur plusieurs sites ; UC14 et UC10 exigent des quantités par lot et par site |
| DCL-05 | Shipment | Ajout de ShipmentLine (expédition × lot × quantité) | Indispensable à la traçabilité (UC7, UC9, UC11) |
| DCL-06 | Mouvements de stock | Ajout de StockMovement | Le brief exige l'historique des mouvements ; aucun UC ne le stockait |
| DCL-07 | Statuts d'alerte | NEW, ACKNOWLEDGED, RESOLVED, CLOSED | Diagramme de classes (OPEN, ACKNOWLEDGED, CLOSED) et UC5 (NEW, IN\_PROGRESS, RESOLVED, CLOSED) divergeaient |
| DCL-08 | Statuts de recommandation | PROPOSED, ADJUSTED, VALIDATED, REJECTED, SUPERSEDED ; l'état « expédié » est porté par l'expédition | Trois listes différentes entre diagramme de classes, UC10 et UC13 |
| DCL-09 | Statut de lot | Ajout de QUARANTINED | Exigé par UC12 et UC14 |
| DCL-10 | Recommandation de transport | Ajout de TransportLane (coût, durée, distance par centre × site × mode) | Le modèle ISM ne permettait pas de calculer coût et délai |
| DCL-11 | Order et ReplenishmentRequest | Une seule entité Order, typée (AUTOMATIC, EXCEPTIONAL, MANUAL, SUPPLIER\_PURCHASE), origine centre ou fournisseur ; la demande exceptionnelle d'UC15 devient une Order EXCEPTIONAL | UC15 créait une notion parallèle ; le lien Supplier – Order du diagramme de classes ne distinguait pas achats et réapprovisionnements |
| DCL-12 | AuditLog | Une seule entité AuditEvent, catégories SECURITY et BUSINESS | Couvre UC2 et toute la journalisation SC sans doublon |
| DCL-13 | Diagramme de cas d'utilisation | Ajout de UC0 (authentification), UC16 (retrait de l'ancien outil), UC17 (journal et tableau de bord sécurité), UC18 (canal en ligne simulé) | Exigés par AP et SC, absents du diagramme |
| DCL-14 | Retrait de l'ancien outil | Classé obligatoire | Marqué « Optional » dans le dossier « UC diagram », alors que le brief le place dans les fonctionnalités obligatoires |
| DCL-15 | View Orders (UC6) | Classé obligatoire | Marqué « bonus feature » par ISM, alors que le brief exige que les fournisseurs consultent leurs commandes |
| DCL-16 | Mot de passe | Argon2id ou bcrypt de coût 12 minimum, sel individuel | ISM indiquait bcrypt sans paramètre ; exigence SC sur les dérivés robustes |
| DCL-17 | View Dashboard (UC8) | Étendu au planificateur, limité à sa région | Le brief cite « administrateurs et planificateurs » |
| DCL-18 | AlertType | Ajout de STOCK\_OUT, EXPIRED, QUALITY\_ISSUE, SECURITY, DELIVERY\_CHANGED et d'une priorité | Besoins d'UC3, UC10, UC12 et de SC |

## Annexe B – Traçabilité cas d'utilisation ↔ exigences

| Cas d'utilisation | Exigences | Règles |
| --- | --- | --- |
| UC0 Authentification | EF-AUTH-01 à 09, SEC-01 à 03, SEC-09, SEC-10, SEC-20 | RG-ACC-05 |
| UC1 Manage Replenishment | EF-REP-01, EF-REP-02 | RG-05, RG-06 |
| UC2 Manage Users | EF-USR-01 à 10 | RG-USR-02, RG-ACC-04 |
| UC3 Manage Stock | EF-STK-07 à 11 | RG-01, RG-03, RG-04 |
| UC4 Manage Data | EF-REF-01 à 07 | RG-02, RG-05 |
| UC5 Manage Alerts | EF-ALR-01 à 09 | RG-ALR |
| UC6 View Orders | EF-ORD-01 à 04 | RG-ACC-03 |
| UC7 Manage Shipment | EF-SHP-01 à 10 | RG-01, RG-02, RG-REC |
| UC8 View Dashboard | EF-DSH-01 à 04, 06 | RG-KPI |
| UC9 View Incoming Deliveries | EF-SHP-11 à 14 | — |
| UC10 Adjust System Recommendation | EF-SHP-17 à 21 | RG-01, RG-02, RG-REC |
| UC11 Trigger Network-Wide Recall | EF-RCL-01 à 07, EF-TRC-01 à 04 | PH-02 |
| UC12 Handle Quality Issue | EF-QLT-01 à 06 | PH-02 |
| UC13 Review System Recommendation | EF-SHP-15, EF-SHP-16 | RG-REC |
| UC14 View Site Stock | EF-STK-01 à 06, EF-STK-12 à 14 | RG-03 |
| UC15 Request Exceptional Replenishment | EF-REP-03 à 05 | RG-01 |
| UC16 Retrait de l'ancien outil | EF-LEG-01 à 06 | — |
| UC17 Journal et tableau de bord sécurité | EF-AUD-01 à 07, EF-DSH-05 | — |

## Annexe C – Glossaire

| Terme | Définition |
| --- | --- |
| ADR | Architecture Decision Record : fiche courte qui consigne une décision technique, ses options et sa justification |
| Chaîne du froid | Maintien d'un produit thermosensible (par exemple un vaccin à 2–8 °C) dans sa plage de température du stockage à la livraison |
| CIP / GTIN | Codes officiels d'identification d'un médicament |
| CSRF | Falsification de requête inter-sites : une page tierce fait exécuter une action à un utilisateur connecté |
| ETA | Heure d'arrivée estimée d'une expédition |
| FEFO | First Expired, First Out : on sort d'abord le lot qui périme le plus tôt |
| Golden master | Test qui compare la sortie d'un système à une sortie de référence enregistrée |
| IDOR | Accès direct à un objet d'autrui en modifiant un identifiant dans la requête |
| MoSCoW | Méthode de priorisation : Must, Should, Could, Won't |
| ProblemDetail | Format standard de réponse d'erreur HTTP (RFC 9457) pris en charge par Spring |
| RBAC | Contrôle d'accès fondé sur les rôles |
| Verrouillage optimiste | Chaque enregistrement porte une version ; une mise à jour fondée sur une version périmée est refusée |
