# EnchèresLive — Application répartie d'enchères en temps réel

Mini-projet de Développement d'Applications Réparties (DAR) — LSI 3, FSS.

## Description

EnchèresLive est une application répartie permettant à plusieurs utilisateurs de
participer à des enchères en temps réel depuis un navigateur. Un vendeur crée un lot
avec une durée ; les enchérisseurs placent des offres ; le prix se met à jour en direct
sur tous les écrans connectés ; le lot se clôture automatiquement et le gagnant est
notifié.

## Technologies réparties utilisées

| Technologie | Rôle |
|---|---|
| **RMI** | Cœur métier distant : création de lots, enchères, clôture, consultation. Appelé par le backend web. |
| **JMS (ActiveMQ embarqué, Topic)** | Diffusion des événements (`NOUVELLE_OFFRE`, `LOT_CLOTURE`) sur le Topic `encheres.notifications`. |
| **Socket TCP** | Push temps réel : le serveur TCP diffuse chaque événement à tous les clients connectés (backend web) pour mise à jour immédiate de l'interface. |

## Architecture
[Navigateur] --HTTP/polling--> [BackendWeb :8080]
| RMI (1099) | TCP client (5000)
v v
[EnchereServiceImpl] --> [ServeurTCP :5000]
|
| publie
v
[Broker JMS embarqué :61616]

text

Flux d'une enchère :
1. Le navigateur appelle `POST /api/enchere`.
2. Le backend appelle `encherir(...)` via **RMI**.
3. Le service RMI valide, met à jour le lot, publie un `Evenement` sur **JMS**.
4. Le service RMI pousse aussi l'événement au **serveur TCP**, qui le diffuse au backend.
5. Le navigateur, en polling sur `/api/events`, affiche la mise à jour.

## Structure du projet
encheres-live/
├── src/main/java/tn/uss/encheres/
│ ├── common/ → Lot, Evenement, EnchereService (interface RMI)
│ ├── server/ → EnchereServiceImpl, ServeurTCP, ServeurPrincipal, BrokerEmbarque
│ └── web/ → BackendWeb (HttpServer + endpoints REST)
├── webapp/ → index.html, app.js, style.css
├── pom.xml
└── README.md

text

## Prérequis

- **JDK 23** (ou 17+)
- **Maven 3.9+**
- Aucune installation de broker externe : ActiveMQ est **embarqué**.

## Lancement

1. Compiler :
   ```bash
   mvn clean compile
Démarrer le serveur (broker JMS + registry RMI + service + TCP) :

bash
mvn exec:java -Dexec.mainClass="tn.uss.encheres.server.ServeurPrincipal"
ou lancer ServeurPrincipal depuis IntelliJ.

Démarrer le backend web (dans un second terminal / run configuration) :

bash
mvn exec:java -Dexec.mainClass="tn.uss.encheres.web.BackendWeb"
Ouvrir http://localhost:8080 dans le navigateur.

Démonstration
Créer un lot (nom, prix de départ, durée en secondes).

Ouvrir un second onglet sur http://localhost:8080.

Enchérir dans les deux onglets : le prix se met à jour en temps réel.

Attendre la clôture : le gagnant est affiché, l'événement LOT_CLOTURE apparaît.

Auteurs

Walid Souissi

Samar Jmal

Encadrantes
Amal ABID

Zeineb DAOUD
