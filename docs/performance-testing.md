---
title: Pruebas de carga
---

Gatling permite observar cómo responde el flujo de conversión cuando llegan solicitudes concurrentes. Se eligió medir una operación completa y su posterior consulta, no únicamente una ruta de salud.

## Escenario

Antes de medir se levantan Experiencia, Soporte y H2 en memoria, se inicia un simulador HTTP de GoREST y se registra una tasa para USD a PEN. Se emite un JWT de prueba para evitar que el costo de autenticar en cada solicitud distorsione la medición de la conversión.

Cada usuario virtual realiza una conversión de 100 USD y, si obtiene un resultado correcto, consulta el identificador retornado. La respuesta debe conservar el solicitante autenticado y el importe calculado.

```mermaid
flowchart LR
    G["Gatling"] --> A["POST conversión"]
    A -->|"201 + importe correcto"| B["GET histórico"]
    B -->|"200 + auditoría correcta"| C["Métricas y aserciones"]
    A -->|"Error"| C
```

## Perfil configurado

| Parámetro | Valor predeterminado |
|---|---:|
| Llegada inicial | 1 usuario/s |
| Carga objetivo | 20 usuarios/s |
| Rampa | 10 segundos |
| Carga sostenida | 30 segundos |
| Duración de inyección | 40 segundos |
| P95 máximo | 1500 ms |
| Solicitudes fallidas | Hasta 1 % |

Es un modelo de llegada abierta: los usuarios se inyectan por segundo, independientemente de cuántas solicitudes estén todavía en ejecución. Cada usuario puede generar dos solicitudes HTTP.

La simulación también requiere que exista un número positivo de solicitudes exitosas. P95 significa que, como mínimo, el 95 % de las latencias observadas no supera el umbral configurado; no es el promedio.

## Ejecución

```bash
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification load
```

Para ajustar la carga en un entorno autorizado:

```bash
docker compose -f compose.certification.yml -p reto-certificacion run --rm --entrypoint mvn certification \
  -B -pl acceptance-tests -am verify -Pload \
  -Dload.usersPerSecond=20 \
  -Dload.rampSeconds=10 \
  -Dload.durationSeconds=30 \
  -Dload.p95Millis=1500
```

El reporte queda en `acceptance-tests/target/gatling/`. Conviene conservar el reporte, el commit, las características del equipo y los parámetros utilizados.

## Interpretación

El escenario mide las dos APIs reales con H2 en memoria y GoREST simulado. Esto facilita repetir la prueba y evita saturar un proveedor público. No representa el rendimiento de una infraestructura bancaria ni el comportamiento de GoREST en Internet.

Los límites de latencia y errores son objetivos propuestos para el reto; no constituyen un SLA definido por el banco. No se dispone todavía de métricas de ejecución certificadas.
