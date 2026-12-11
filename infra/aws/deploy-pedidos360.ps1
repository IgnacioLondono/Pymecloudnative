# Pedidos360 en AWS Academy — mismos servicios que hospital (sin EC2)
# Cognito (reusa pool) + Amplify + API GW JWT + Lambda BFF + ECS Rabbit/Kafka ya montados
$ErrorActionPreference = 'Continue'
$Region = if ($env:AWS_DEFAULT_REGION) { $env:AWS_DEFAULT_REGION } else { 'us-east-1' }
$env:AWS_DEFAULT_REGION = $Region
$PREFIX = 'pedidos360'
$HospitalDeploy = Join-Path $PSScriptRoot '..\..\..\infra\aws\last-deploy.json'
if (-not (Test-Path $HospitalDeploy)) { throw "Falta hospital last-deploy.json (monta hospital primero)" }
$h = Get-Content $HospitalDeploy -Raw | ConvertFrom-Json
$Account = (aws sts get-caller-identity --query Account --output text).Trim()
Write-Host "Account=$Account Pedidos360 deploy (reuse Cognito/ECS)"

$POOL_ID = $h.POOL_ID
$ISSUER = $h.ISSUER
$COGNITO_HOSTED = $h.COGNITO_HOSTED

# Amplify app
$APP_ID = aws amplify list-apps --query "apps[?name=='$PREFIX-web'].appId | [0]" --output text
if (-not $APP_ID -or $APP_ID -eq 'None') {
  $APP_ID = (aws amplify create-app --name "$PREFIX-web" --platform WEB --query 'app.appId' --output text).Trim()
  aws amplify create-branch --app-id $APP_ID --branch-name main 2>$null | Out-Null
} else { $APP_ID = $APP_ID.Trim() }
$FRONT_URL = "https://main.$APP_ID.amplifyapp.com"
Write-Host "AMPLIFY=$FRONT_URL"

# Cognito app client for Pedidos360
$CLIENT_ID = aws cognito-idp list-user-pool-clients --user-pool-id $POOL_ID --query "UserPoolClients[?ClientName=='$PREFIX-web'].ClientId | [0]" --output text
$callbacks = @('http://localhost:5173', 'http://localhost:4173', $FRONT_URL, $h.FRONT_URL)
if (-not $CLIENT_ID -or $CLIENT_ID -eq 'None') {
  $CLIENT_ID = (aws cognito-idp create-user-pool-client `
    --user-pool-id $POOL_ID `
    --client-name "$PREFIX-web" `
    --no-generate-secret `
    --allowed-o-auth-flows code `
    --allowed-o-auth-scopes openid email phone `
    --allowed-o-auth-flows-user-pool-client `
    --supported-identity-providers COGNITO `
    --callback-urls $callbacks `
    --logout-urls $callbacks `
    --explicit-auth-flows ALLOW_USER_SRP_AUTH ALLOW_REFRESH_TOKEN_AUTH `
    --query 'UserPoolClient.ClientId' --output text).Trim()
} else {
  $CLIENT_ID = $CLIENT_ID.Trim()
  aws cognito-idp update-user-pool-client `
    --user-pool-id $POOL_ID `
    --client-id $CLIENT_ID `
    --allowed-o-auth-flows code `
    --allowed-o-auth-scopes openid email phone `
    --allowed-o-auth-flows-user-pool-client `
    --supported-identity-providers COGNITO `
    --callback-urls $callbacks `
    --logout-urls $callbacks `
    --explicit-auth-flows ALLOW_USER_SRP_AUTH ALLOW_REFRESH_TOKEN_AUTH | Out-Null
}
Write-Host "CLIENT=$CLIENT_ID"

# Lambda BFF
$ROLE_ARN = (aws iam get-role --role-name LabRole --query Role.Arn --output text).Trim()
$lambdaDir = Join-Path $env:TEMP "$PREFIX-lambda"
New-Item -ItemType Directory -Force -Path $lambdaDir | Out-Null
Copy-Item (Join-Path $PSScriptRoot '..\..\demo-api\lambda.mjs') (Join-Path $lambdaDir 'lambda.mjs') -Force
$zip = Join-Path $env:TEMP "$PREFIX-bff.zip"
if (Test-Path $zip) { Remove-Item $zip -Force }
Compress-Archive -Path (Join-Path $lambdaDir '*') -DestinationPath $zip -Force
$FN = "$PREFIX-bff"
aws lambda get-function --function-name $FN 2>$null | Out-Null
if ($LASTEXITCODE -eq 0) {
  aws lambda update-function-code --function-name $FN --zip-file "fileb://$zip" | Out-Null
} else {
  aws lambda create-function `
    --function-name $FN `
    --runtime nodejs20.x `
    --role $ROLE_ARN `
    --handler lambda.handler `
    --zip-file "fileb://$zip" `
    --timeout 20 `
    --memory-size 256 | Out-Null
}
$FN_ARN = (aws lambda get-function --function-name $FN --query Configuration.FunctionArn --output text).Trim()

# API Gateway HTTP + JWT
$API_ID = aws apigatewayv2 get-apis --query "Items[?Name=='$PREFIX-api'].ApiId | [0]" --output text
if (-not $API_ID -or $API_ID -eq 'None') {
  $API_ID = (aws apigatewayv2 create-api `
    --name "$PREFIX-api" `
    --protocol-type HTTP `
    --cors-configuration "AllowOrigins=*,AllowMethods=GET,POST,PUT,DELETE,OPTIONS,AllowHeaders=authorization,content-type,MaxAge=86400" `
    --query ApiId --output text).Trim()
  $INT = (aws apigatewayv2 create-integration --api-id $API_ID --integration-type AWS_PROXY --integration-uri $FN_ARN --payload-format-version 2.0 --query IntegrationId --output text).Trim()
  $AUTH = (aws apigatewayv2 create-authorizer `
    --api-id $API_ID `
    --authorizer-type JWT `
    --identity-source '$request.header.Authorization' `
    --name cognito-jwt `
    --jwt-configuration "Audience=$CLIENT_ID,Issuer=$ISSUER" `
    --query AuthorizerId --output text).Trim()
  foreach ($route in @(
    'GET /api/health',
    'GET /api/orders', 'POST /api/orders', 'PUT /api/orders/{id}/status',
    'GET /api/catalog/products', 'POST /api/catalog/products',
    'GET /api/report/kpis', 'GET /api/report/top-products',
    'GET /api/audit/timeline'
  )) {
    $needsJwt = $route -ne 'GET /api/health'
    if ($needsJwt) {
      aws apigatewayv2 create-route --api-id $API_ID --route-key $route --target "integrations/$INT" --authorization-type JWT --authorizer-id $AUTH | Out-Null
    } else {
      aws apigatewayv2 create-route --api-id $API_ID --route-key $route --target "integrations/$INT" | Out-Null
    }
  }
  aws apigatewayv2 create-stage --api-id $API_ID --stage-name '$default' --auto-deploy 2>$null | Out-Null
  aws lambda add-permission --function-name $FN --statement-id "apigw-$API_ID" --action lambda:InvokeFunction --principal apigateway.amazonaws.com --source-arn "arn:aws:execute-api:${Region}:${Account}:${API_ID}/*" 2>$null | Out-Null
} else {
  $API_ID = $API_ID.Trim()
}
$API_URL = "https://$API_ID.execute-api.$Region.amazonaws.com"

# Rabbit topology Pedidos360 on ECS n1
$rabbitHost = ([uri]$h.RABBIT_N1).Host
$pair = 'hospital:hospital'
$API = "http://${rabbitHost}:15672/api"
$tmp = Join-Path $env:TEMP 'p360-rmq.json'
function Put-R([string]$path, [string]$json) {
  Set-Content $tmp $json -Encoding ascii -NoNewline
  curl.exe -s -u $pair -H 'content-type: application/json' -X PUT "$API$path" --data-binary "@$tmp" | Out-Null
}
Put-R '/exchanges/%2f/cmd.direct' '{"type":"direct","durable":true}'
Put-R '/exchanges/%2f/cmd.topic' '{"type":"topic","durable":true}'
foreach ($q in @('q.order.notify', 'q.order.ticket', 'q.order.document')) {
  Put-R "/queues/%2f/$q.dlq" '{"durable":true}'
  Put-R "/queues/%2f/$q" ("{`"durable`":true,`"arguments`":{`"x-dead-letter-exchange`":`"`",`"x-dead-letter-routing-key`":`"$q.dlq`"}}")
}
curl.exe -s -u $pair -H 'content-type: application/json' -X POST "$API/bindings/%2f/e/cmd.direct/q/q.order.notify" --data '{"routing_key":"order.notify"}' | Out-Null
curl.exe -s -u $pair -H 'content-type: application/json' -X POST "$API/bindings/%2f/e/cmd.direct/q/q.order.ticket" --data '{"routing_key":"order.ticket"}' | Out-Null
curl.exe -s -u $pair -H 'content-type: application/json' -X POST "$API/bindings/%2f/e/cmd.topic/q/q.order.document" --data '{"routing_key":"order.#"}' | Out-Null
Write-Host "Rabbit Pedidos360 topology OK on $rabbitHost"

$out = [ordered]@{
  PREFIX = $PREFIX
  FRONT_URL = $FRONT_URL
  AMPLIFY_APP_ID = $APP_ID
  API_URL = $API_URL
  API_ID = $API_ID
  POOL_ID = $POOL_ID
  CLIENT_ID = $CLIENT_ID
  ISSUER = $ISSUER
  COGNITO_HOSTED = $COGNITO_HOSTED
  USER = $h.USER
  PASS = $h.PASS
  KAFKA_UI = $h.KAFKA_UI
  RABBIT_N1 = $h.RABBIT_N1
  RABBIT_N2 = $h.RABBIT_N2
  RABBIT_USER = 'hospital'
  RABBIT_PASS = 'hospital'
  LAMBDA_BFF = $FN
  NOTE = 'Mismos servicios cloud que hospital: Cognito, API GW JWT, Amplify, ECS Rabbit 2 nodos, Kafka UI Fargate. Compose local RF=3 en pedidos360/infra.'
}
$summary = Join-Path $PSScriptRoot 'last-deploy-pedidos360.json'
($out | ConvertTo-Json -Depth 5) | Set-Content $summary -Encoding utf8
Write-Host "======== PEDIDOS360 LISTO ========"
$out.GetEnumerator() | ForEach-Object { Write-Host "$($_.Key)=$($_.Value)" }
Write-Host "Saved: $summary"
