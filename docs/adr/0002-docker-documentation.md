---
title: ADR 0002 · Docker y documentación
sidebar_label: Docker y documentación
---

**Estado:** compilación y levantamiento local comprobados el 17 de diciembre de 2026, con los tres contenedores saludables (`9e07ada`).

## Contexto

Para que el evaluador pueda revisar el reto sin preparar por separado Java, Maven y Node.js, se incorpora Docker Compose. Además, se publica la documentación como un sitio navegable, con diagramas y contratos en un mismo lugar.

## Decisión

Un Dockerfile multistage del backend genera las dos imágenes de ejecución. La primera etapa Maven ejecuta el ciclo package; las etapas finales contienen el JAR correspondiente y un entorno Java 21, con un usuario no privilegiado.

Se agrega un contenedor de documentación que construye Docusaurus 3.10.2 con Node.js 22 y sirve los archivos estáticos mediante Nginx no privilegiado. Los documentos de la carpeta `docs/` son la única fuente de contenido. Mermaid permite visualizar los diagramas sin mantener imágenes independientes de esos diagramas.

Experiencia y Soporte usan una red interna, y únicamente Experiencia tiene salida hacia GoREST. El portal no utiliza las variables de seguridad de las APIs. Los puertos publicados se limitan al equipo local y la base H2 se conserva en un volumen. El arranque no requiere configuración manual: Compose proporciona una cuenta de demostración, Soporte genera y conserva la clave interna en un volumen separado, y Experiencia genera su propia clave de firma.

Los health checks de las APIs consultan Actuator sin exponer detalles de los componentes ni otros endpoints de gestión. El health check de Nginx verifica su respuesta HTTP. La salud de Experiencia no certifica por sí misma que GoREST esté disponible.

La presentación utiliza una paleta azul y amarilla de referencia y el logotipo atribuido a Banco Pichincha en Wikimedia Commons. La compilación descarga ese archivo sin redibujarlo, comprueba su tamaño y checksum y lo incluye en el sitio estático. El portal se identifica expresamente como documentación de un reto, no como un servicio oficial.

## Alternativas consideradas

Mantener solo el README habría sido más sencillo, pero dificultaría navegar por los contratos, pruebas y decisiones. Usar un sitio separado duplicaría los documentos o introduciría otro repositorio sin una necesidad técnica. Docusaurus permite conservar el contenido en Markdown dentro del mismo proyecto.

Publicar el puerto de Soporte simplificaría las pruebas manuales directas, pero expondría un servicio que solo debe recibir llamadas internas. Se mantiene privado; Karate verifica sus contratos directamente en el entorno aislado de pruebas.

## Consecuencias

La primera compilación requiere acceso a los registros de imágenes, Maven, npm y la fuente pública del logotipo. El archivo del logotipo queda local en el sitio construido; no se descarga desde el navegador. El volumen H2 debe conservarse entre arranques.

Las dependencias directas de Docusaurus se fijan a versiones concretas. La generación y revisión del package-lock queda pendiente de la primera instalación reproducible, por lo que aún no se afirma una compilación completamente reproducible.

La certificación utiliza otro archivo Compose, `compose.certification.yml`, con Maven 3.9.12 y Java 21. Los controles se ejecutan sin levantar las aplicaciones ni configurar sus secretos. Se conservan los reportes en el repositorio local y las dependencias en un volumen dedicado.

No se han agregado pipelines ni despliegues externos. La compilación de las imágenes y los gates deben verificarse antes de considerar cerrada la entrega.
