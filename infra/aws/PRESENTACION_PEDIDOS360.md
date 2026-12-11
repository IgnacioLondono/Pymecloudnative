# Pedidos360 (PyME) — enlaces cloud (mismos servicios que hospital)

| Qué | Link |
|---|---|
| **Frontend Amplify** | https://main.d27rlvpt0f16d3.amplifyapp.com |
| **API Manager (API GW)** | https://fsvn4ccdw2.execute-api.us-east-1.amazonaws.com |
| **Cognito (IDaaS)** | pool `us-east-1_GHQmiFHBP` · usuario demo (credenciales en entrega) |
| **Kafka UI (ECS)** | http://54.167.58.223:8080 |
| **Rabbit n1** | http://3.81.211.103:15672 (usuario admin; credenciales en entrega) |
| **Rabbit n2** | http://54.91.144.184:15672 |
| **Compose RF=3 local** | `pedidos360/infra/docker-compose.kafka.yml` + UI `http://localhost:8090` |

Rabbit Pedidos360: exchanges `cmd.direct` / `cmd.topic`; colas `q.order.notify|ticket|document` + DLQ.

Local (sin nube): http://localhost:5173
