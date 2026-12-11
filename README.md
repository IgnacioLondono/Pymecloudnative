# Pedidos360 — EFT DSY1107

Plataforma cloud-native para gestion de pedidos y despacho de PyMEs (panaderias/cafes).

**Estudiantes:** Ignacio Londono · Gonzalo Viveros

## Arquitectura
- Frontend React + OIDC (IDaaS Cognito en AWS Academy; el caso cita Azure AD — mismo patron OAuth2/OIDC/JWT)
- BFF + microservicios Spring Boot 3 (orders, catalog, notify, report, audit)
- RabbitMQ 2 nodos (commands/notificaciones + DLQ + admin)
- Kafka 3 Zookeeper + 3 brokers RF=3 (orders.events + audit.timeline)
- API Manager: AWS API Gateway JWT

## Levantar local
```bash
cd infra
docker network create pedidos360_net || true
docker compose -f docker-compose.rabbit.yml up -d
docker compose -f docker-compose.kafka.yml up -d
docker compose -f docker-compose.kafka-ui.yml up -d
# Compilar servicios (Maven) y correr, o usar docker-compose.apps.yml tras build
cd ../frontend-pedidos360 && npm i && npm run dev
```

## Puertos
| Servicio | Puerto |
|---|---|
| frontend | 5173 |
| bff | 8080 |
| orders | 8081 |
| catalog | 8082 |
| notify | 8083 |
| report | 8084 |
| audit | 8085 |
| rabbit-admin | 8086 |
| kafka-admin | 8087 |
| Rabbit Mgmt | 15672 |
| Kafka UI | 8088 |
