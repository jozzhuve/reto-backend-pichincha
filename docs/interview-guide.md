---
title: Sustentación técnica
---

La explicación puede empezar por el flujo que pide el enunciado: una persona solicita la conversión, Experiencia valida su autenticación y al usuario en GoREST, y Soporte calcula y guarda el resultado con la tasa aplicada. Después conviene mostrar el histórico y comprobar que una actualización de tasa no afecta las operaciones anteriores.

## ¿Por qué dos aplicaciones?

La separación evita que la API que atiende al cliente dependa directamente de la base de datos. Experiencia puede cambiar sus integraciones sin trasladar la lógica monetaria; Soporte puede evolucionar su persistencia sin exponerla al cliente.

## ¿Por qué R2DBC y no JPA?

El reto exige programación reactiva. WebFlux por sí solo no hace que una llamada JDBC sea no bloqueante. Por eso se usa R2DBC y el caso de uso devuelve Mono de principio a fin. Las tareas costosas de CPU, como la verificación BCrypt, se ejecutan fuera del event loop.

## ¿Cómo se evita perder la auditoría?

La identidad autenticada se obtiene del JWT y el usuario se valida externamente. Se registran junto con el resultado, la fecha y la tasa utilizada en una única fila. El registro histórico no necesita consultar la tasa vigente para reconstruir el importe.

## ¿Cómo se manejan los errores?

Las reglas de dominio pueden emitir una excepción checked; el caso de uso la integra en el flujo reactivo. Los errores de aplicación e integración se representan mediante una excepción unchecked con código funcional. Se distingue una tasa inexistente de un conflicto, de un proveedor indisponible o de un timeout.

No se realizan reintentos automáticos de una conversión: ante una respuesta perdida, el registro podría existir ya. Una solución de producción debería incorporar una estrategia explícita de idempotencia.

## ¿Cómo se garantiza la calidad?

Las pruebas unitarias cubren reglas y errores; las de integración ejercitan JWT, WebFlux y H2. Karate prueba el flujo completo y Gatling comprueba los objetivos de carga en un escenario controlado. Los resultados deben mostrarse a partir de reportes reales, no de las metas configuradas.

## ¿Qué cambiaría en producción?

La autenticación de demostración se reemplazaría por un proveedor de identidad administrado, con roles de operación y administración de tasas. Se evaluaría una base de datos de producción, comunicación cifrada entre servicios, gestión centralizada de secretos, monitoreo, idempotencia y reglas de auditoría acordadas con negocio.

El propósito de este reto no es anticipar toda esa infraestructura, sino demostrar que el diseño tiene responsabilidades claras, errores manejados y una forma verificable de probarlo.
