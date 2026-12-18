---
title: Calidad y certificación
---

La revisión técnica no se limita a comprobar que la API responda. También se revisan las reglas de programación, los límites de arquitectura, la cobertura, el riesgo de las dependencias y el comportamiento bajo carga.

## Controles disponibles

Desde la raíz del repositorio, con Docker Compose:

```bash
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification quality
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification karate
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification security
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification load
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification release
```

El contenedor utiliza Maven 3.9.12 y Java 21. No requiere que las APIs, H2 o Docusaurus estén levantados ni utiliza las claves de las aplicaciones. Karate y Gatling inicializan sus propios servicios durante la prueba. El código se monta desde el repositorio, los reportes se conservan en los directorios `target/` y el caché de Maven queda en un volumen Docker dedicado.

Cada comando devuelve un código distinto de cero si falla algún control. No es necesario ejecutar todos los comandos uno detrás de otro para volver a certificar el mismo código: `release` reúne calidad, cobertura, pruebas funcionales y seguridad; `load` comprueba el rendimiento por separado.

| Gate | Qué verifica |
|---|---|
| quality | JUnit, integración, ArchUnit, Checkstyle, PMD, CPD, SpotBugs, FindSecBugs y JaCoCo |
| karate | Casos de éxito y error mediante HTTP contra las dos APIs |
| security | Vulnerabilidades conocidas de las dependencias con OWASP Dependency-Check |
| load | Conversiones y lecturas del histórico bajo carga con Gatling |
| release | Calidad, cobertura, Karate y seguridad en un ciclo Maven |

## Reglas y umbrales

| Control | Condición |
|---|---|
| Checkstyle | Sin infracciones, incluye presencia de JavaDoc |
| PMD y SpotBugs | Sin infracciones según las reglas configuradas |
| CPD | Duplicación evaluada con un umbral de 75 tokens |
| ArchUnit | Se respetan los límites de los servicios y sus puertos |
| JaCoCo, instrucciones | Cobertura mínima de 74 % por módulo aplicable |
| JaCoCo, líneas | Cobertura mínima de 75 % |
| JaCoCo, ramas | Cobertura mínima de 52 % |
| OWASP | El build falla con hallazgos no suprimidos de CVSS igual o superior a 7 |
| Karate | Todos los escenarios descubiertos pasan; no se admite una suite vacía |
| Gatling | P95 de hasta 1500 ms, como máximo 1 % de fallos y solicitudes exitosas |

Las clases de arranque de Experiencia y Soporte conservan la excepción puntual `PMD.UseUtilityClass` de PUKLLAY Core: Spring debe instanciarlas como configuración de aplicación, por lo que no son clases de utilidad estática. La regla se mantiene habilitada en el resto del código.

SpotBugs conserva la detección `EI_EXPOSE_REP2` con una excepción por campo para `ExchangeService.repository`, siguiendo el criterio de PUKLLAY Core para dependencias Spring inyectadas y compartidas. No se excluyen DTO, entidades ni claves criptográficas.

Los umbrales son criterios de aprobación, no resultados medidos. Las supresiones de otros dominios no se trasladan automáticamente. En OWASP, cualquier excepción futura requiere evidencia de falso positivo, identificación del paquete y de la vulnerabilidad, y una fecha de expiración.

Para los gates `security` y `release` se requiere la variable `NVD_API_KEY` configurada externamente. Su valor nunca debe aparecer en los documentos ni en los reportes compartidos.

## Cierre del entorno de pruebas

Las pruebas HTTP consumen las respuestas y cierran su contexto al terminar la clase. Los entornos de Karate y Gatling cierran explícitamente las dos aplicaciones y el simulador. En las pruebas se usa `server.shutdown=immediate` una vez finalizadas las solicitudes, para evitar competir con el cierre de Surefire. La configuración de las aplicaciones desplegadas conserva el cierre gradual de Spring Boot.

## Evidencias

| Reporte | Ubicación relativa al módulo |
|---|---|
| JUnit / integración | target/surefire-reports |
| JaCoCo | target/site/jacoco |
| Checkstyle | target/checkstyle-result.xml |
| PMD | target/pmd.xml |
| SpotBugs | target/spotbugsXml.xml |
| OWASP | target/dependency-check |
| Karate | acceptance-tests/target/karate-reports (desde la raíz) |
| Gatling | acceptance-tests/target/gatling (desde la raíz) |

Para certificar una entrega se deben conservar los reportes asociados al commit evaluado. No se considera aprobado un gate únicamente porque su configuración esté presente en el repositorio.

## Documentación

El portal utiliza Docusaurus y el build falla si detecta enlaces internos rotos. El script de preparación verifica la imagen del logotipo. La compilación del sitio no forma parte del gate Maven y se comprueba de manera independiente durante la construcción de su imagen Docker.

## Estado

En las ejecuciones locales en Docker del 17 de diciembre de 2026, Maven, los controles de calidad, cobertura y Karate finalizaron satisfactoriamente antes del ajuste de Gatling. La prueba de carga del commit `ab5a3d4` también finalizó con `PICHINCHA gate load: PASS`.

El 17 de diciembre de 2026, a las 21:58 (hora de Lima), se comprobó el arranque de los contenedores del commit `9e07ada`: `docker compose ps` mostró `documentation`, `support` y `experience` en estado `running (healthy)`. Esto confirma la construcción y disponibilidad local del portal y las APIs, sin sustituir las pruebas funcionales ni certificar la disponibilidad de GoREST.

El análisis OWASP aún no cuenta con evidencia de ejecución. Los resultados y el reporte de carga se describen en [Pruebas de carga](performance-testing.md); la [matriz de pruebas](test-matrix.md) identifica las comprobaciones implementadas.
