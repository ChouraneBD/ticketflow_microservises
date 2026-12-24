# TicketFlow - DEV 4

## Responsabilites
- TF-401 : Payment Service
- TF-402 : Emission des billets
- TF-403 : Consultation, verification et annulation
- TF-501 : MCP Server

## Technologies
Java 21, Spring Boot, Spring AI MCP,
Spring Security, Kafka, JPA, H2, Maven, Postman.

## Fonctionnalites
- Paiement simule et idempotence
- Publication des evenements de paiement
- Generation de billets uniques
- Controle des droits de consultation
- Verification et invalidation des billets
- Quatre outils MCP en lecture seule
- Validation stricte des arguments MCP
- Clients HTTP Event et Booking

## Outils MCP
- search_public_events
- get_public_event
- get_my_bookings
- get_booking_status

## Ports locaux
- Payment Service : 8085
- Ticket Service : 8094 (standalone)
- AI Assistant Service : 8088
- Kafka : 9092

## Tests valides
- Postman : 45/45 assertions
- JUnit Payment : 6/6
- JUnit Ticket : 6/6
- JUnit MCP : 6/6
- MCP mock initial : 10/10

## Profils locaux
- Payment : standalone,demo,kafka-demo
- Ticket : standalone,demo
- MCP : mock ou mcp-real

## Integration restante
Les clients MCP HTTP sont implementes et testes
avec un serveur HTTP simule.

La connexion aux API reelles et la fourniture
d'une identite client authentifiee restent
a valider avec l'equipe.

Les profils demo et mock ne sont pas destines
a la production.
