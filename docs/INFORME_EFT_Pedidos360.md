# Informe EFT — Pedidos360 (DSY1107)

| Campo | Valor |
|---|---|
| Estudiantes | Ignacio Londoño · Gonzalo Viveros |
| Caso | Pedidos360 — PyMEs panaderías/cafés |
| Asignatura | DSY1107 Desarrollo Cloud Native I |

## Objetivo
Implementar plataforma distribuida de pedidos/despacho con microservicios, IDaaS (OIDC/JWT), API Manager, clúster RabbitMQ y arquitectura Kafka.

## Mapeo caso → implementación
| Caso (ejemplo docente) | Implementación entregada |
|---|---|
| Azure AD + MSAL Angular | IDaaS Cognito OIDC (Academy) + React; mismo flujo OAuth2/OIDC/JWT |
| EC2 + docker-compose | Compose local + ECS Fargate en lab (sin EC2/MSK denegados) |
| orders/catalog/notify/report/audit | Microservicios Spring Boot equivalentes |
| Rabbit commands + DLQ | 2 nodos compose + colas/DLQ/exchanges direct+topic + rabbit-admin |
| Kafka events + audit | 3 ZK + 3 brokers RF=3; topics `orders.events` y `audit.timeline` + kafka-admin |

## Componentes
- `frontend-pedidos360` — dashboard, pedidos, catálogo, reportes, auditoría
- `ms-pedidos360-bff` — API facade
- `ms-pedidos360-orders` — CRUD + publish Rabbit/Kafka
- `ms-pedidos360-catalog` — productos/stock
- `ms-pedidos360-notify` — consumer Rabbit + DLQ logging
- `ms-pedidos360-report` — consumer Kafka KPIs
- `ms-pedidos360-audit` — consumer Kafka timeline
- `ms-pedidos360-rabbit-admin` / `ms-pedidos360-kafka-admin`
- `infra/docker-compose.rabbit.yml` / `kafka.yml` / `kafka-ui.yml` / `apps.yml`

## Conclusión
Se entrega el caso Pedidos360 alineado a la rúbrica EFT (IDaaS, API Manager, Rabbit 2 nodos, Kafka 3ZK+3brokers, admins, front/back).
