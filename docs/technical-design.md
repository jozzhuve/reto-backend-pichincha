---
title: Diseño de la solución
---

## Organización del código

El repositorio utiliza un reactor Maven con cuatro módulos.

| Módulo | Responsabilidad |
|---|---|
| common | Contratos, reglas monetarias, excepciones y seguridad compartida |
| experience-api | Autenticación, validación de usuario y orquestación |
| support-api | Administración de tasas, cálculo, auditoría y persistencia |
| acceptance-tests | Entorno controlado para pruebas de API y carga |

Las dos aplicaciones pueden ejecutarse sin el portal. El módulo de pruebas no se incluye en las imágenes finales.

## Programación reactiva

Los controladores y los casos de uso retornan `Mono` para las operaciones de un solo resultado. WebClient realiza las llamadas HTTP y R2DBC se comunica con H2 sin introducir un acceso JDBC en el flujo de aplicación.

El servicio de Experiencia encadena la validación del par con la búsqueda del usuario y la llamada a Soporte. Si alguna operación falla, Reactor interrumpe la cadena y propaga el error. No se utiliza `block()` en el código productivo. Las tareas de arranque y preparación de pruebas tienen un ciclo de vida distinto al de las solicitudes HTTP.

BCrypt es una operación costosa de CPU. La verificación de la contraseña se ejecuta sobre un scheduler bounded elastic para no ocupar el event loop de Netty durante el cálculo.

## Cálculo monetario

La clase `Money` utiliza BigDecimal. Antes de multiplicar el importe por la tasa, verifica el par, la precisión de origen y la tasa positiva. El resultado se redondea con HALF_UP a los decimales de la moneda de destino.

Ejemplo: 100 USD a una tasa ilustrativa de 3.75 PEN/USD produce 375.00 PEN. Para una moneda de destino como JPY, se utiliza la cantidad de decimales correspondiente a esa moneda, no un redondeo fijo de dos posiciones.

## Tratamiento de excepciones

Se separan dos clases de errores:

- `ConversionValidationException` extiende Exception. Es una excepción checked para reglas monetarias que el caso de uso debe considerar.
- `ApiException` extiende RuntimeException. Es una excepción unchecked que representa conflictos, recursos inexistentes o fallos controlados de una dependencia, junto con su estado HTTP y código funcional.

Una validación checked se incorpora al flujo reactivo mediante `Mono.fromCallable`. De esta manera se conserva la excepción original como señal de error. El manejador común `ApiErrorHandler` convierte las excepciones en respuestas HTTP y evita enviar detalles internos al cliente.

## Integraciones

GoREST se consulta mediante una URL configurable. El adaptador comprueba que el identificador retornado coincida con el solicitado y que el nombre esté presente y tenga una longitud válida. Los fallos de conexión, respuestas no válidas y tiempos de espera se traducen a errores funcionales.

Para Soporte se utiliza un cliente HTTP independiente con un JWT de audiencia interna. Los errores de negocio conocidos se conservan; los fallos de comunicación se clasifican como indisponibilidad o timeout.

Cada integración tiene un tiempo de espera configurable de 3 segundos por defecto. Como las dos llamadas son secuenciales, ese valor no constituye un SLA total de 3 segundos.

## JavaDoc

Las clases y métodos Java incluyen documentación junto al código. El perfil de calidad incorpora controles Checkstyle de presencia de JavaDoc. Si se necesita la referencia HTML, se puede generar localmente con Maven:

```bash
mvn -B -pl common,experience-api,support-api -am javadoc:javadoc
```

La salida se genera en las carpetas de reportes de Maven de cada módulo. El portal presenta el diseño y los contratos; no sustituye los comentarios de referencia del código.
