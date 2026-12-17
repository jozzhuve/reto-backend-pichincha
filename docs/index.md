---
title: Cambio de moneda
sidebar_label: Inicio
slug: /
description: Guía de la solución backend, su arquitectura, sus contratos y la forma de probarla.
---

# Cambio de moneda

El reto consiste en construir un backend que permita convertir un importe entre dos monedas y dejar constancia de quién solicitó la operación. Para resolverlo se separó la interacción con el cliente de la lógica de cambio y de la base de datos.

La API de Experiencia recibe las solicitudes, autentica al cliente y verifica el usuario en GoREST. La API de Soporte administra los tipos de cambio, calcula el importe y guarda el resultado junto con la auditoría. Ambas se comunican por HTTP y utilizan programación reactiva.

## Por dónde empezar

| Si quieres... | Consulta |
|---|---|
| Levantar los servicios y el portal | [Puesta en marcha](deployment-guide.md) |
| Entender cómo se relacionan las APIs | [Arquitectura](architecture.md) |
| Probar una conversión y revisar los errores | [Contratos REST](api-contracts.md) |
| Entender qué se guarda y cómo se protege | [Datos](database-design.md) y [Seguridad](security-design.md) |
| Revisar las pruebas y criterios de entrega | [Calidad](quality-gates.md) y [Trazabilidad](requirements-traceability.md) |

## Alcance

Esta es una solución preparada para un reto técnico. No procesa transferencias bancarias, no mantiene saldos de clientes y no realiza compras o ventas de divisas reales. Los tipos de cambio se registran manualmente para la demostración; los importes calculados son informativos.

Los servicios se prepararon para ejecutarse localmente con Docker Compose. La documentación no realiza operaciones sobre los datos ni necesita autenticarse contra las APIs.

:::note Estado de validación
El código, los casos de prueba y la configuración de Docker están versionados. Los resultados de compilación, pruebas, carga y seguridad deben obtenerse al ejecutar los controles descritos en esta guía. No se presentan cifras de pruebas que no se hayan ejecutado.
:::

El logotipo identifica el contexto del reto. Este sitio es material de evaluación técnica, no un canal oficial de Banco Pichincha. La imagen de referencia se obtiene de [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Banco_Pichincha_logo.svg), donde se atribuye al banco.
