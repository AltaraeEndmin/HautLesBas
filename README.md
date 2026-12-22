# HautLesBas

## Description

HautLesBas est une API REST permettant de gérer un inventaire de chaussettes et les ventes d'une boutique.

L'application utilise Java, Maven, une base de données H2 et un serveur HTTP. Les données sont conservées dans une base de données locale.

## Prérequis

- Java JDK 25
- Maven
- Un outil pour envoyer des requêtes HTTP, comme Postman

## Compilation et exécution

Ouvrir un terminal à la racine du projet, dans le dossier contenant `pom.xml`.

### Compiler le projet

```bash
mvn clean compile
```

### Exécuter le projet

```bash
mvn exec:java -Dexec.mainClass="ca.hautlesbas.Main"
```

Le serveur démarre sur le port 8000.

L'API est ensuite accessible à l'adresse :

```text
http://localhost:8000
```

Pour arrêter le serveur, utiliser `Ctrl + C` dans le terminal.

## Exemples de requêtes

Les exemples suivants peuvent être exécutés avec Postman. Pour les requêtes contenant du JSON, sélectionner **Body → raw → JSON**.

### 1. Ajouter une chaussette

**Méthode :** POST

**Chemin :**
```text
/chaussettes
```

**URL complète :**
```text
http://localhost:8000/chaussettes
```

**Corps :**
```json
{
  "taille": "medium",
  "couleur": "rose",
  "tissu": "coton",
  "prix": 7.50
}
```

**Réponse attendue :** `201 Created`

La chaussette est ajoutée à l'inventaire. Son identifiant est généré automatiquement.

### 2. Rechercher les chaussettes par couleur

**Méthode :** GET

**Chemin :**
```text
/chaussettes?couleur=rose
```

**URL complète :**
```text
http://localhost:8000/chaussettes?couleur=rose
```

**Corps :** Aucun.

**Réponse attendue :** `200 OK`

Retourne les chaussettes disponibles dont la couleur est rose.

### 3. Créer une nouvelle vente

**Méthode :** POST

**Chemin :**
```text
/ventes
```

**URL complète :**
```text
http://localhost:8000/ventes
```

**Corps :**
```json
{
  "client": "Jean Tremblay",
  "chaussettes": [
    {
      "id": 1
    }
  ]
}
```

**Réponse attendue :** `201 Created`

Une nouvelle vente est créée. La date est automatiquement définie à la date du jour et la chaussette vendue n'est plus disponible dans l'inventaire.

Remplacer l'identifiant `1` par celui d'une chaussette réellement disponible.

### 4. Ajouter des chaussettes à une vente existante

**Méthode :** PATCH

**Chemin :**
```text
/ventes/1
```

**URL complète :**
```text
http://localhost:8000/ventes/1
```

**Corps :**
```json
{
  "chaussettes": [
    {
      "id": 2
    }
  ]
}
```

**Réponse attendue :** `200 OK`

La chaussette est ajoutée à la vente existante et devient indisponible dans l'inventaire.

Remplacer l'identifiant de la vente et celui de la chaussette par des identifiants valides.

### 5. Annuler une vente

**Méthode :** DELETE

**Chemin :**
```text
/ventes/1
```

**URL complète :**
```text
http://localhost:8000/ventes/1
```

**Corps :** Aucun.

**Réponse attendue :** `200 OK`

La vente est supprimée et les chaussettes associées redeviennent disponibles dans l'inventaire.

### 6. Exemple de requête avec une erreur

**Méthode :** POST

**Chemin :**
```text
/ventes
```

**URL complète :**
```text
http://localhost:8000/ventes
```

**Corps :**
```json
{
  "client": "Jean Tremblay",
  "chaussettes": [
    {
      "id": 9999
    }
  ]
}
```

**Réponse attendue :** `404 Not Found`

Une erreur est retournée puisque la chaussette avec l'identifiant `9999` n'existe pas.

## Notes importantes

- Les identifiants des chaussettes et des ventes sont générés automatiquement par la base de données.
- Une chaussette vendue ne peut pas être vendue une deuxième fois tant qu'elle n'est pas retournée à l'inventaire.
- Les ventes peuvent être consultées avec `GET /ventes`.
- Les chaussettes disponibles peuvent être consultées avec `GET /chaussettes`.
- Les données sont conservées dans le dossier `data` du projet.
