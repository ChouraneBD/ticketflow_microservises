# TicketFlow - DEV 5

## Responsable
Yassine Hailoul -Ilyass Mohammed Nadi

## Tâches
- TF-106
- TF-404
- TF-405
- TF-502

## Modules développés

### ticketflow-common
- Événements partagés
- Constantes Kafka
- TicketIssuedEvent

### notification-service
- Consommation des événements Kafka
- Préparation des notifications
- Gestion de l'idempotence
- Persistance avec Spring Data JPA et H2
- Association des comptes Telegram
- Envoi de notifications Telegram

### ai-assistant-service
- Telegram Webhook
- Gestion des conversations
- Intégration Ollama avec Qwen2.5:3B
- Communication avec notification-service

## Technologies

Java 21, Spring Boot, Maven, Apache Kafka,
Docker, Spring Data JPA, H2, Telegram Bot API,
Ollama, JUnit 5 et Mockito.

## Commandes Telegram

| Commande | Description |
|---|---|
| /start | Démarrer le bot |
| /help | Afficher les commandes |
| /reset | Réinitialiser la conversation |
| /link CODE | Associer un compte TicketFlow |

## Ports

| Service | Port |
|---|---|
| Notification Service | 8086 |
| AI Assistant Service | 8088 |
| Kafka | 9092 |
| Ollama | 11434 |

## Installation

### Modèle IA

```bash
ollama pull qwen2.5:3b
```

### Construction Docker

```bash
docker compose -f infra/docker-compose.yml -f infra/compose.dev5.yml build notification-service ai-assistant-service
```

### Démarrage

```bash
docker compose -f infra/docker-compose.yml -f infra/compose.dev5.yml up -d notification-service ai-assistant-service
```

## Variables d'environnement

- TELEGRAM_BOT_TOKEN
- TELEGRAM_WEBHOOK_SECRET
- TELEGRAM_INTERNAL_SECRET
- TELEGRAM_ENABLED
- OLLAMA_URL
- OLLAMA_MODEL

Les secrets doivent être configurés hors du dépôt Git.

## Tests automatisés

| Module | Tests réussis |
|---|---:|
| Notification Service | 3 |
| AI Assistant Service | 8 |
| Total | 11 |

## Validations restantes

- Association avec un compte client authentifié
- Envoi réel de notifications Telegram
- Validation du démarrage complet sous Docker

Le modèle IA répond aux questions générales
sans accéder directement aux réservations réelles.