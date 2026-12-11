# Pedidos360 en AWS Academy

Reutilizar el patrón del lab hospital (sin EC2/MSK):

1. **IDaaS:** Cognito (OIDC/JWT) — el caso menciona Azure AD; en Academy Cognito cumple el indicador IDaaS.
2. **API Manager:** API Gateway HTTP API + JWT authorizer → BFF / Lambdas.
3. **Front:** Amplify Hosting (`frontend-pedidos360` build).
4. **Rabbit / Kafka UI:** ECS Fargate (como `hospital2216-kafka` / rabbit n1-n2).
5. **BD:** RDS MySQL o H2 local.

Credenciales demo Cognito del lab (si el pool sigue activo): ver `../hospital` `infra/aws/PRESENTACION_AWS.md`.
