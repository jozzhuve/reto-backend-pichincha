---
title: ADR 0001 · Diseño del backend
sidebar_label: Diseño del backend
---

**Estado:** aceptado para la demostración, sujeto a certificación técnica.

El enunciado define el resultado que deben entregar las dos APIs, pero no precisa todas las reglas de negocio ni las decisiones de implementación. Este documento explica las que se tomaron para resolverlo.

## Separación de servicios

Experiencia se ocupa de la interacción con el cliente y la validación externa. Soporte administra las tasas y conserva los registros. Se eligió un único repositorio Maven con dos aplicaciones para facilitar el levantamiento y las pruebas sin acoplar sus responsabilidades.

No se eligió un gateway o un sistema de mensajería porque la operación debe devolver el importe calculado y el reto solo pide dos APIs.

## Acceso a datos reactivo

Se utiliza R2DBC con H2 en vez de JPA/JDBC. Las interfaces de salida separan las operaciones de negocio de sus implementaciones HTTP y de base de datos. Un enfoque bloqueante en la persistencia habría contradicho el objetivo del flujo reactivo.

## Reglas monetarias

La tasa se configura para un par dirigido. No se deriva la tasa inversa y no se convierte una moneda a sí misma. Se usa BigDecimal con precisión ISO 4217 y HALF_UP. El motivo es evitar los errores de aproximación de los tipos numéricos binarios y mantener una regla de redondeo explícita.

## Auditoría y trazabilidad

La identidad autenticada y el usuario de GoREST se tratan como datos distintos. La conversión conserva ambos, el importe, el resultado, la tasa original y la fecha UTC. El histórico se limita al solicitante. Actualizar la tasa no cambia el registro de una conversión anterior.

Los intentos fallidos se devuelven como errores funcionales; no se incorporó una tabla de intentos fallidos ni un historial separado de todas las modificaciones de tasas.

## Seguridad

Se utilizan dos claves HS256 independientes y audiencias diferentes; Docker genera las claves locales si no se proporcionan por configuración externa. Experiencia emite tokens internos de corta duración para Soporte. El login de demostración no pretende sustituir un proveedor de identidad institucional. No se almacenan credenciales reales en el repositorio.

## Manejo de errores

Se emplea una excepción checked para validaciones monetarias y una unchecked para errores de aplicación. El manejador común devuelve códigos funcionales y oculta detalles internos.

## Validación técnica

La suite Karate arranca ambas aplicaciones con H2 y JWT reales y simula únicamente GoREST. Gatling utiliza el mismo enfoque para obtener mediciones repetibles sin generar carga contra un servicio ajeno. Las pruebas unitarias y de integración cubren las partes que pueden verificarse por separado.

Los umbrales de calidad reutilizan un perfil previo de ingeniería, adaptado al reactor Maven y sin supresiones de otros dominios. La carga se certifica por separado del gate de release para evitar conflictos entre las dependencias de prueba.

## Alcance y limitaciones

La propuesta se mantiene en el contexto de una evaluación técnica local. No afirma implementar controles productivos del banco, transferencias monetarias, idempotencia distribuida ni cumplimiento regulatorio.

La decisión original de ejecutar los servicios directamente con Java se amplía con Docker y un portal estático de documentación en el [ADR 0002](0002-docker-documentation.md).
