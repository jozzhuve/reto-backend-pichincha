---
title: Matriz de pruebas
---

Las pruebas se organizan desde las reglas de dominio hasta el flujo completo por HTTP. Las unitarias permiten detectar errores sin levantar servicios; las de integración verifican configuración, JWT y persistencia real. Karate y Gatling levantan las dos aplicaciones en un entorno controlado.

## Pruebas Java

| Archivo | Comportamiento |
|---|---|
| MoneyTest | Cálculo, redondeo, moneda inválida, mismo par, importe y tasa no positivos |
| ApiErrorHandlerTest | Estados HTTP, códigos funcionales y ocultación de errores internos |
| JwtTokensTest | Firma, emisor, audiencia y requisitos de la clave |
| SecurityConfigTest | Acceso autenticado, expiración y aislamiento de audiencia |
| ConversionServiceTest | Identidad verificada y detención del flujo cuando falla la validación |
| GoRestClientTest | Respuestas válidas, inexistencia, indisponibilidad, datos incorrectos y timeout |
| SupportClientTest | Contratos remotos y traducción de fallos |
| ExperienceApiTest | Login, rutas, JWT, validaciones y health check |
| SupportApiTest | Registro y consulta de tasas, duplicados, actualización, histórico, autorización y health check |
| ExperienceArchitectureTest | Experiencia no depende de persistencia ni de implementaciones de Soporte |
| SupportArchitectureTest | Soporte no depende de Experiencia; sus casos de uso utilizan un puerto |

## Karate

Los escenarios de `acceptance-tests/src/test/resources/karate/exchange.feature` se ejecutan con las aplicaciones reales, H2 en memoria y JWT. Solo GoREST se reemplaza por un servicio HTTP local que devuelve respuestas conocidas.

| Escenario | Resultado esperado |
|---|---|
| Registrar, consultar y actualizar una tasa | 201 / 200; conserva auditoría |
| Convertir 100 USD a 3.75 PEN/USD | 201; importe 375.00 y CONVERSION_SUCCESS |
| Consultar la conversión tras modificar la tasa | 200; mantiene 3.75 y 375.00 |
| Realizar una nueva conversión tras actualizar | 201; utiliza la tasa nueva |
| Destino JPY | Redondeo a la precisión de destino |
| Tasa duplicada | 409 RATE_EXISTS |
| Tasa inexistente al consultar, actualizar o convertir | 404 RATE_NOT_FOUND |
| Usuario o importe no positivo, moneda mal formada | 400 INVALID_REQUEST |
| Moneda inválida o par idéntico | 400 INVALID_CURRENCY / INVALID_PAIR |
| Exceso de precisión monetaria | 400 INVALID_AMOUNT |
| Usuario inexistente | 404 USER_NOT_FOUND |
| GoREST no disponible | 502 GOREST_ERROR |
| GoREST demora más del timeout | 504 GOREST_TIMEOUT |
| GoREST retorna otro ID o JSON incorrecto | 502 GOREST_INVALID_RESPONSE |
| JWT ausente, inválido o con audiencia incorrecta | 401 |
| Token público contra Soporte | 401 |
| Credenciales incorrectas | 401 INVALID_CREDENTIALS |
| Histórico inexistente o de otro solicitante | 404 CONVERSION_NOT_FOUND |

El runner falla cuando no descubre escenarios o cuando alguno de ellos no cumple sus aserciones. Las claves se generan para cada entorno de prueba; no se requieren credenciales de la demostración ni acceso a GoREST real.

## Gatling

La simulación `ConversionSimulation` genera solicitudes concurrentes de conversión y recuperación del histórico. La tasa se registra antes de comenzar la medición. Se validan los estados HTTP, el resultado monetario, el código funcional y el solicitante almacenado.

Los objetivos y la metodología se describen en [Pruebas de carga](performance-testing.md).

## Alcance de la evidencia

Las tablas describen pruebas implementadas y los resultados que deben producir. No son un reporte de ejecución. Los resultados reales se obtienen con los [gates](quality-gates.md) y deben asociarse al commit que se presenta.
