---
title: Puesta en marcha
---

## Con Docker Compose

Para la evaluación local basta con Docker y Docker Compose v2. Las imágenes se encargan de compilar Java y de construir el sitio de documentación, por lo que no es necesario instalar Maven, Java o Node.js en el equipo anfitrión, tampoco para la certificación.

La primera compilación requiere conexión a los registros de imágenes, los repositorios Maven y npm, y a la fuente pública de la imagen del logotipo. La conversión manual requiere acceso a GoREST.

Desde la raíz del repositorio, en Bash, configura las variables de la cuenta local. El siguiente ejemplo genera dos claves distintas para la sesión actual y solicita una contraseña de demostración sin mostrarla en pantalla:

```bash
export APP_LOGIN_USERNAME=demo
export APP_JWT_SECRET="$(openssl rand -base64 32)"
export APP_SUPPORT_JWT_SECRET="$(openssl rand -base64 32)"
read -r -s -p 'Contraseña local (12 a 72 bytes): ' APP_LOGIN_PASSWORD
printf '\n'
export APP_LOGIN_PASSWORD
```

Las variables deben mantenerse en la misma sesión de terminal o suministrarse mediante un mecanismo local seguro. La plantilla `.env.example` enumera las variables sin proporcionar secretos.

Valida la configuración y levanta los servicios:

```bash
docker compose config --quiet
docker compose up --build -d
docker compose ps
```

| Servicio | Acceso |
|---|---|
| Documentación Docusaurus | [http://localhost:3000](http://localhost:3000) |
| Swagger Experiencia | [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) |
| Estado de Experiencia | [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health) |
| Soporte | Dentro de Docker, http://support:8082 |
| H2 | Volumen exchange-data, dentro de Soporte |

Soporte se inicia primero. Experiencia espera a que su health check sea satisfactorio. Docusaurus no tiene dependencia de las dos APIs durante su ejecución.

Para revisar los mensajes de arranque:

```bash
docker compose logs --tail=100 support experience documentation
```

Para detener los servicios conservando los contenedores y los datos:

```bash
docker compose stop
```

No es necesario limpiar imágenes, volúmenes ni datos para volver a arrancar. Con las variables de entorno disponibles, `docker compose up -d` vuelve a iniciar los servicios.

## Probar una conversión

Abre Swagger o importa `postman/Pichincha.postman_collection.json`. Usa el nombre y contraseña configurados en la sesión anterior y un identificador que exista en GoREST. El identificador 1 que aparece en los ejemplos automatizados pertenece al simulador de pruebas y no se garantiza que exista en el proveedor real.

Primero obtén el token. Registra una tasa para un par que aún no exista, crea una conversión, actualiza la tasa y vuelve a consultar el registro original. Los contratos y los códigos funcionales se detallan en [Contratos REST](api-contracts.md).

En Compose no se expone Soporte directamente. El ítem de Postman que prueba el rechazo de un token público por Soporte no se ejecuta desde el anfitrión con esta topología. Karate verifica ese caso automáticamente en su propio entorno aislado.

## Construcción del portal por separado

Si solo necesitas navegar por la documentación, construye y ejecuta su imagen sin iniciar el backend ni configurar las claves de las aplicaciones:

```bash
docker build -f website/Dockerfile -t pichincha-documentacion .
docker run --rm -p 127.0.0.1:3000:8080 pichincha-documentacion
```

La configuración usa Docusaurus 3.10.2 y Node.js 22 dentro de la imagen. El build verifica el logotipo y utiliza la carpeta `docs/` como fuente única. Las dependencias directas tienen versiones fijas. El lockfile se debe generar y revisar en la primera instalación reproducible; no se ha certificado todavía esa resolución de dependencias.

## Certificación

El levantamiento de los contenedores no reemplaza los controles del backend. La imagen Maven ejecuta las pruebas de la configuración normal durante package. Karate, cobertura, análisis estático, vulnerabilidades y Gatling se ejecutan en un contenedor independiente definido en `compose.certification.yml`. Consulta los [gates de calidad](quality-gates.md).
