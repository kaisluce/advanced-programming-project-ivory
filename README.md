# Supply Chain

Projet d'Advanced Programming (M2).

Pour l'instant, le dépôt ne contient que le **serveur** : une application Spring Boot qui vient d'être initialisée et ne définit encore aucune route.

## Structure

```
.
├── Server/          # Backend Spring Boot (Maven)
│   ├── pom.xml
│   ├── mvnw, mvnw.cmd
│   └── src/
│       ├── main/java/supplychain/server/ServerApplication.java
│       ├── main/resources/application.properties
│       └── test/java/supplychain/server/ServerApplicationTests.java
└── README.md
```

## Prérequis

- **JDK 21** ou plus récent. Vérifier avec :
  ```bash
  java -version
  ```
- **Maven n'est pas nécessaire** : le projet contient le Maven Wrapper (`mvnw` / `mvnw.cmd`), qui télécharge la bonne version de Maven au premier lancement.
- Le port **8080** doit être libre.

## Lancer le serveur

Depuis la racine du dépôt :

**macOS / Linux**
```bash
cd Server
./mvnw spring-boot:run
```

**Windows**
```powershell
cd Server
mvnw.cmd spring-boot:run
```

> Si `./mvnw` renvoie `permission denied`, rendre le script exécutable avec `chmod +x mvnw`.

Le serveur démarre sur <http://localhost:8080>. Comme aucune route n'existe encore, cette adresse affiche une page d'erreur 404 (« Whitelabel Error Page »). C'est normal : cela confirme que le serveur tourne.

Pour l'arrêter : `Ctrl + C`.

## Lancer les tests

```bash
cd Server
./mvnw test
```

## Construire le JAR

```bash
cd Server
./mvnw clean package
java -jar target/Server-0.0.1-SNAPSHOT.jar
```

## Configuration

La configuration se trouve dans `Server/src/main/resources/application.properties`. Par exemple, pour changer le port :

```properties
server.port=9090
```

## Stack

| Élément     | Version |
|-------------|---------|
| Java        | 21      |
| Spring Boot | 4.2.0   |
| Build       | Maven (wrapper) |
