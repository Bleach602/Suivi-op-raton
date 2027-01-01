# Suivi des opérations

Socle initial Spring Boot pour une application de création d'opérations et de suivi public sans compte client.

## Stack

- Java 21
- Spring Boot 3.5.6 / Maven
- Spring Web, Thymeleaf, Spring Security
- Spring Data JPA, PostgreSQL, Validation
- Lombok
- ZXing (QR Code)
- OpenPDF (PDF)
- dotenv-java pour le `.env` local
- Docker et Docker Compose

## Prérequis

- JDK 21
- Maven 3.9+
- Docker Desktop (si lancement via Docker)

## Lancement local sans Docker

1. Copier `.env.example` vers `.env`.
2. Modifier les paramètres de connexion PostgreSQL dans `.env`.
3. Créer la base PostgreSQL correspondante.
4. Lancer :

   ```bash
   mvn spring-boot:run
   ```

L'application écoute sur `http://localhost:8080`.

## Lancement avec Docker Compose

1. Copier `.env.example` vers `.env` si nécessaire.
2. Définir aussi les variables `POSTGRES_DB`, `POSTGRES_USER` et `POSTGRES_PASSWORD` dans `.env`.
3. Lancer :

   ```bash
   docker compose up --build
   ```

L'application sera disponible sur `http://localhost:8080`.

## Déploiement Render ou Railway

Le dépôt contient un `Dockerfile` compatible avec un déploiement basé sur Docker.

En production :
- créer une base PostgreSQL managée ;
- configurer `DB_URL`, `DB_USERNAME` et `DB_PASSWORD` dans les variables d'environnement du service ;
- configurer `JPA_DDL_AUTO=validate` ;
- activer `THYMELEAF_CACHE=true` ;
- ne pas téléverser le fichier `.env` ;
- utiliser les sauvegardes PostgreSQL de la plateforme ou une stratégie dédiée.

Pour Railway, `DB_URL` doit être une URL JDBC, par exemple `jdbc:postgresql://hôte:port/base`.
Pour Render, utiliser les paramètres de connexion de la base PostgreSQL et construire l'URL JDBC.

## Sécurité : état du socle

La configuration protège `/admin/**` et laisse `/suivi/**` public. Spring Security fournit actuellement le formulaire de connexion par défaut.

**Important :** aucun compte administrateur métier n'est encore créé. La gestion des utilisateurs, le chargement des comptes depuis PostgreSQL, les rôles et les règles fines seront implémentés dans les prochaines étapes. Ne pas considérer ce squelette comme prêt à exposer en production avant cette étape.

## Base de données

`JPA_DDL_AUTO=update` est prévu uniquement pour le développement initial.
En production, utiliser `validate` et mettre en place des migrations versionnées (Flyway ou Liquibase) avant les premières données réelles.
