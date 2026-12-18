# Reto backend Pichincha

Solución de conversión de moneda con Java 21, Spring Boot, WebFlux, R2DBC, H2 y JWT. La API de Experiencia autentica al solicitante y verifica el usuario en GoREST; Soporte administra las tasas, calcula y registra las conversiones.

## Arranque local con Docker

Requiere Docker Compose v2 y acceso a Internet para la primera compilación. No es necesario instalar Java, Maven ni Node.js para levantar las aplicaciones, el portal o ejecutar los controles de calidad.

Desde la raíz del repositorio:

```bash
docker compose up -d
```

La primera vez Docker construye las imágenes si todavía no existen. Para comprobar el estado, ejecuta `docker compose ps`. No es necesario crear un archivo `.env` ni exportar variables.

**Cuenta local de demostración:** usuario `demo`, contraseña `DemoPichincha2026!`. La colección Postman ya incluye estos valores.

| Servicio | Dirección |
|---|---|
| Portal Docusaurus | http://localhost:3000 |
| Swagger de Experiencia | http://localhost:8081/swagger-ui.html |
| Health de Experiencia | http://localhost:8081/actuator/health |
| Soporte | Red interna de Docker, puerto 8082 |
| H2 | Volumen persistente exchange-data |

El puerto 8082 no se publica al anfitrión; Docker genera las dos claves JWT de forma independiente sin incluirlas en Git ni en las imágenes. La cuenta de demostración solo es adecuada para esta evaluación local. La guía incluye la configuración opcional y la construcción independiente del portal mediante Docker.

## Documentación

La carpeta [docs/](docs/) contiene las fuentes Markdown que Docusaurus publica. No se mantienen dos versiones de los mismos documentos.

| Documento | Contenido |
|---|---|
| [Inicio](docs/index.md) | Alcance y navegación |
| [Reglas de negocio](docs/functional-requirements.md) | Requisitos y decisiones funcionales |
| [Arquitectura](docs/architecture.md) | Componentes y diagramas de secuencia y despliegue |
| [Diseño técnico](docs/technical-design.md) | Programación reactiva, cálculo y excepciones |
| [Datos](docs/database-design.md) | Esquema y auditoría |
| [Seguridad](docs/security-design.md) | JWT y límites del entorno |
| [Puesta en marcha](docs/deployment-guide.md) | Docker, ejecución local y Postman |
| [Contratos REST](docs/api-contracts.md) | Endpoints, solicitudes y errores |
| [Calidad y certificación](docs/quality-gates.md) | Gates y reportes |
| [Matriz de pruebas](docs/test-matrix.md) | Escenarios y cobertura funcional |
| [Pruebas de carga](docs/performance-testing.md) | Gatling y objetivos |
| [Trazabilidad](docs/requirements-traceability.md) | Requisitos frente a implementación y evidencia |
| [Decisiones](docs/adr/0001-design-decisions.md) | Diseño del backend |
| [Docker y documentación](docs/adr/0002-docker-documentation.md) | Decisión de empaquetado |
| [Sustentación](docs/interview-guide.md) | Fundamentos del diseño |

La colección [Postman](postman/Pichincha.postman_collection.json) permite probar los flujos principales. Usa un usuario que exista en GoREST y las credenciales de la cuenta local. Las reglas de contribución se encuentran en [CONTRIBUTING.md](CONTRIBUTING.md).

## Publicación del portal

La documentación puede publicarse de forma independiente desde el panel de Heroku mediante la integración con GitHub y el buildpack de Node.js. El backend y H2 permanecen en Docker Compose local. Consulta las instrucciones de [Puesta en marcha](docs/deployment-guide.md#publicación-del-portal-en-heroku).

## Verificación del backend

Los controles se ejecutan desde la raíz en un contenedor Maven con Java 21, independiente de las APIs y del portal. No se necesitan las credenciales de las aplicaciones para ejecutar las pruebas.

```bash
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification quality
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification karate
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification security
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification load
docker compose -f compose.certification.yml -p reto-certificacion run --rm certification release
```

El gate release reúne calidad, cobertura, Karate y seguridad. Gatling se ejecuta por separado. Para security y release se requiere NVD_API_KEY en el entorno de la terminal. La compilación normal de la imagen Docker no sustituye estos controles. Los reportes se conservan en los directorios `target/` de los módulos; las dependencias de Maven se conservan en un volumen Docker.

## Estado de la entrega

La certificación local en Docker del 17 de diciembre de 2026 registró compilación satisfactoria, pruebas de calidad y cobertura, Karate y Gatling. Calidad, cobertura y Karate se comprobaron en ejecuciones anteriores al ajuste de Gatling.

| Control | Resultado observado |
|---|---|
| Compilación Maven | Aprobado |
| Calidad del código y cobertura | Aprobado |
| Pruebas funcionales Karate | Aprobado |
| Gatling (`ab5a3d4`) | Aprobado: 1410 solicitudes exitosas, 0 % de fallos y P95 de 11 ms |
| OWASP Dependency-Check | Sin evidencia de ejecución |
| Construcción de Docusaurus y arranque de las APIs (`9e07ada`) | Aprobado: los tres servicios en estado `healthy` |

Los resultados de carga se detallan en [Pruebas de carga](docs/performance-testing.md). No se declara aprobado el gate `release` sin evidencia del análisis de dependencias.

Este proyecto se limita a la evaluación técnica; solo la documentación puede publicarse de forma independiente. El logotipo se utiliza para identificar el contexto del reto; no se trata de una aplicación oficial de Banco Pichincha.
