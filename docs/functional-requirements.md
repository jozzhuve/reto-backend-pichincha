---
title: Alcance y reglas de negocio
---

## Qué pide el reto

Se necesitan dos APIs. La primera se comunica con el cliente, autentica al solicitante, verifica el usuario mediante GoREST y delega las operaciones de base de datos. La segunda registra, actualiza y consulta tipos de cambio, y conserva los datos de las conversiones realizadas.

La operación recibe el identificador del usuario, el importe y las monedas de origen y destino. El resultado incluye el importe convertido y el tipo de cambio utilizado. En la base de datos debe quedar el nombre del usuario, los importes inicial y final, la tasa y la fecha del proceso, además de quién solicitó el cambio.

El enunciado exige Java, Spring Boot, programación reactiva, H2, manejo de excepciones, JWT, Swagger, documentación y una colección Postman o SOAPUI.

## Reglas que se aplican

| Regla | Comportamiento |
|---|---|
| Par dirigido | USD a PEN y PEN a USD son configuraciones distintas. No se calcula una tasa inversa automáticamente. |
| Monedas | Se aceptan códigos ISO 4217 con una precisión monetaria soportada; las monedas deben ser diferentes. |
| Importe | Debe ser positivo y respetar los decimales de la moneda de origen. |
| Tipo de cambio | Debe ser positivo. No se permite registrar dos veces el mismo par. |
| Conversión | Se multiplica el importe por la tasa registrada y se redondea según la moneda de destino, con HALF_UP. |
| Usuario | Se verifica en GoREST antes de solicitar la conversión a Soporte. |
| Solicitante | Se obtiene del subject del JWT; no se toma de un campo enviado por el cliente. |
| Histórico | Una conversión registrada no cambia si posteriormente se actualiza la tasa. |

## Decisiones que no estaban detalladas

El identificador consultado en GoREST corresponde al usuario beneficiario de la operación. El solicitante es la cuenta autenticada. Pueden ser personas diferentes y ambos datos se conservan. El reto no establece que deban coincidir.

La consulta del histórico se limita al solicitante que creó el registro. El tipo de cambio se registra y actualiza por separado; si no existe, se devuelve un error en lugar de estimar una tasa.

Se registran las conversiones que llegan a realizarse. No se incorporó una tabla de auditoría de intentos fallidos ni un historial completo de cambios de tasas. El registro de la tasa mantiene los datos de su última modificación.

Estas decisiones se desarrollan en el [registro de arquitectura](adr/0001-design-decisions.md).
