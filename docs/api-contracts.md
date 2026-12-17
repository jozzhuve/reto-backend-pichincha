---
title: Contratos REST
---

La API de Experiencia es el punto de entrada del cliente. Las operaciones de Soporte se muestran como referencia de integración interna. Los ejemplos utilizan una tasa ficticia y un usuario previamente validado.

## Autenticación

`POST /auth/token`

```json
{
  "username": "demo",
  "password": "<contraseña configurada localmente>"
}
```

Si las credenciales son correctas, devuelve HTTP 200, un `accessToken`, `tokenType` con valor Bearer y `expiresIn` en segundos. Las siguientes operaciones requieren el encabezado `Authorization: Bearer <token>`.

## Operaciones

| Método | Experiencia | Soporte | Éxito |
|---|---|---|---|
| POST | `/api/v1/exchange-rates` | `/internal/v1/exchange-rates` | 201 |
| GET | `/api/v1/exchange-rates/{source}/{target}` | `/internal/v1/exchange-rates/{source}/{target}` | 200 |
| PUT | `/api/v1/exchange-rates/{source}/{target}` | `/internal/v1/exchange-rates/{source}/{target}` | 200 |
| POST | `/api/v1/conversions` | `/internal/v1/conversions` | 201 |
| GET | `/api/v1/conversions/{id}` | `/internal/v1/conversions/{id}` | 200 |

### Registrar una tasa

`POST /api/v1/exchange-rates`

```json
{
  "sourceCurrency": "USD",
  "targetCurrency": "PEN",
  "rate": 3.75
}
```

Los códigos son de tres letras mayúsculas y la tasa debe ser positiva, con un máximo de ocho dígitos enteros y ocho decimales. La respuesta contiene también `updatedBy` y `updatedAt`.

Si el par existe, se devuelve HTTP 409 con código `RATE_EXISTS`.

### Actualizar y consultar

`PUT /api/v1/exchange-rates/USD/PEN`

```json
{
  "rate": 4.00
}
```

El cambio aplica a las conversiones futuras. El par debe existir. La consulta `GET /api/v1/exchange-rates/USD/PEN` recupera la tasa vigente; una tasa inexistente devuelve HTTP 404.

### Realizar una conversión

`POST /api/v1/conversions`

```json
{
  "userId": 1,
  "amount": 100.00,
  "sourceCurrency": "USD",
  "targetCurrency": "PEN"
}
```

| Campo | Validación |
|---|---|
| userId | Entero positivo; debe existir en GoREST |
| amount | Positivo; hasta doce dígitos enteros y cuatro decimales, respetando además la precisión de origen |
| sourceCurrency | Moneda ISO 4217 soportada, tres letras mayúsculas |
| targetCurrency | Moneda ISO 4217 soportada, distinta del origen |

Experiencia incorpora el nombre obtenido en GoREST al comando de Soporte. El solicitante se propaga mediante el JWT interno, no como parte editable del JSON.

Respuesta ilustrativa para una tasa de 3.75:

```json
{
  "id": "9a47f0b5-2fae-4af9-a9d8-59b67a168d03",
  "userId": 1,
  "userName": "Usuario de prueba",
  "requestedBy": "demo",
  "amount": 100.00,
  "convertedAmount": 375.00,
  "sourceCurrency": "USD",
  "targetCurrency": "PEN",
  "exchangeRate": 3.75,
  "createdAt": "2026-01-01T00:00:00Z",
  "code": "CONVERSION_SUCCESS",
  "message": "Conversión realizada correctamente."
}
```

La consulta `GET /api/v1/conversions/{id}` devuelve el histórico al solicitante que lo registró. No recalcula el importe. El UUID o el solicitante incorrecto devuelven 404 cuando el registro no está disponible para esa identidad.

## Respuestas de error

```json
{
  "code": "RATE_NOT_FOUND",
  "message": "No existe un tipo de cambio para las monedas solicitadas."
}
```

| HTTP | Código | Cuándo ocurre |
|---|---|---|
| 400 | INVALID_REQUEST | Campos obligatorios, formato o rango incorrectos |
| 400 | INVALID_PAIR | Monedas iguales |
| 400 | INVALID_CURRENCY | Moneda inválida o no soportada |
| 400 | INVALID_AMOUNT | Importe o precisión de origen no válidos |
| 400 | INVALID_RATE | Tasa no positiva detectada en la regla monetaria |
| 401 | INVALID_CREDENTIALS | Credenciales incorrectas |
| 404 | USER_NOT_FOUND | Usuario inexistente en GoREST |
| 404 | RATE_NOT_FOUND | Par sin tasa |
| 404 | CONVERSION_NOT_FOUND | Conversión inexistente o no perteneciente al solicitante |
| 409 | RATE_EXISTS | Par ya registrado |
| 502 | GOREST_ERROR | Proveedor no disponible o error de comunicación |
| 502 | GOREST_INVALID_RESPONSE | Datos del proveedor inválidos |
| 502 | SUPPORT_ERROR | Fallo de comunicación o respuesta no esperada de Soporte |
| 502 | SUPPORT_INVALID_RESPONSE | Respuesta de Soporte vacía o inválida |
| 504 | GOREST_TIMEOUT | Tiempo de espera agotado en GoREST |
| 504 | SUPPORT_TIMEOUT | Tiempo de espera agotado en Soporte |
| 500 | INTERNAL_ERROR | Fallo interno no clasificado |

El manejador también contempla `SUPPORT_REJECTED` para errores de negocio remotos cuyo contenido no se puede interpretar y `HTTP_ERROR` para errores HTTP del framework. Los filtros de seguridad pueden retornar 401 o 403 antes de que la solicitud alcance al controlador; esos casos utilizan la respuesta estándar de Spring Security.

Swagger se encuentra en [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) con los servicios levantados.
