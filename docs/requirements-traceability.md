---
title: Trazabilidad de requisitos
---

Esta matriz relaciona los puntos visibles del enunciado con el código y la evidencia que permite verificarlos. Se incluyen también las ampliaciones de calidad incorporadas al proyecto.

| Requisito del reto | Implementación | Comprobación prevista |
|---|---|---|
| Dos APIs independientes | experience-api y support-api | Karate con ambas aplicaciones |
| Autenticar las solicitudes | AuthController, SecurityConfig, JwtTokens | SecurityConfigTest y Karate |
| Verificar usuario mediante GoREST | UserDirectory, GoRestClient | GoRestClientTest y Karate |
| Obtener nombre del usuario | ConversionService y ConversionCommand | ConversionServiceTest y Karate |
| Delegar operaciones de datos a Soporte | ExchangeGateway, SupportClient | ExperienceArchitectureTest y Karate |
| Registrar tipo de cambio | ExchangeController, ExchangeService | SupportApiTest y Karate |
| Actualizar tipo de cambio | ExchangeService, ExchangeRepository | SupportApiTest y Karate |
| Buscar tipo de cambio | ExchangePort, ExchangeRepository | SupportApiTest y Karate |
| Calcular importe convertido | Money, ConversionResult | MoneyTest y Karate |
| Registrar quién solicitó la operación | Subject JWT y requested_by | SupportApiTest y Karate |
| Guardar nombre, importes, tasa y fecha | Tabla conversions, R2DBC | SupportApiTest y Karate |
| Java y Spring Boot | Reactor Maven y clases de arranque | Compilación Maven |
| Programación reactiva | WebFlux, Reactor, WebClient, R2DBC | Revisión de código y pruebas |
| Persistencia H2 | Schema SQL y ExchangeRepository | SupportApiTest y Karate |
| Excepciones | ConversionValidationException, ApiException, ApiErrorHandler | MoneyTest, ApiErrorHandlerTest y Karate |
| JWT | Claves y audiencias independientes | JwtTokensTest, SecurityConfigTest y Karate |
| Postman o SOAPUI | Colección Postman | Ejecución manual |
| Swagger | Springdoc WebFlux | Inspección y prueba de OpenAPI |
| Documentación de arquitectura | Docusaurus, diagramas y ADR | Build del portal y revisión de diseño |

## Ampliaciones incorporadas

| Criterio | Implementación | Comprobación prevista |
|---|---|---|
| Casos de éxito y error | Suite Karate | Gate karate |
| Pruebas de carga | ConversionSimulation | Gate load |
| Calidad estática | Perfiles Maven y reglas en config | Gate quality |
| Cobertura | JaCoCo | Gate quality |
| Vulnerabilidades | OWASP Dependency-Check | Gate security |
| JavaDoc | Comentarios Java y comprobaciones Checkstyle | Gate quality |
| Arranque local | Dockerfile y compose.yml | Docker Compose y health checks |
| Certificación en contenedor | compose.certification.yml | Gates ejecutados con Docker Compose |
| Portal de documentación | Docusaurus con Mermaid y Nginx | Compilación y consulta del sitio |

## Cómo cerrar la evaluación

Para cada fila debe distinguirse entre tener el código implementado y haberlo comprobado. Las ejecuciones locales de calidad, cobertura, Karate y carga finalizaron satisfactoriamente. La [guía de calidad](quality-gates.md) registra su estado y la [prueba de carga](performance-testing.md) recoge las métricas obtenidas. Los controles restantes requieren su propia evidencia: no se marca automáticamente toda la matriz como aprobada.
