---
title: Puesta en marcha
---

## Con Docker Compose

Para la evaluación local basta con Docker y Docker Compose v2. Las imágenes se encargan de compilar Java y de construir el sitio de documentación, por lo que no es necesario instalar Maven, Java o Node.js en el equipo anfitrión, tampoco para la certificación.

La primera compilación requiere conexión a los registros de imágenes, los repositorios Maven y npm, y a la fuente pública de la imagen del logotipo. La conversión manual requiere acceso a GoREST.

Desde la raíz del repositorio:

```bash
docker compose up -d
docker compose ps
```

No se requiere configurar variables manualmente. Docker construye las imágenes que aún no existen y las aplicaciones generan las claves JWT de forma automática.

| Cuenta de demostración | Valor |
|---|---|
| Usuario | `demo` |
| Contraseña | `DemoPichincha2026!` |

Si deseas personalizar la cuenta o las claves, utiliza las variables opcionales de `.env.example` mediante un archivo `.env` local no versionado. La cuenta incluida es exclusivamente para la evaluación local.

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

No es necesario limpiar imágenes, volúmenes ni datos para volver a arrancar. `docker compose up -d` vuelve a iniciar los servicios. Si cambias el código, ejecuta `docker compose up --build -d`.

## Probar una conversión

Abre Swagger o importa `postman/Pichincha.postman_collection.json`. Usa la cuenta de demostración incluida en la colección (o los valores personalizados) y un identificador que exista en GoREST. El identificador 1 que aparece en los ejemplos automatizados pertenece al simulador de pruebas y no se garantiza que exista en el proveedor real.

Primero obtén el token. Registra una tasa para un par que aún no exista, crea una conversión, actualiza la tasa y vuelve a consultar el registro original. Los contratos y los códigos funcionales se detallan en [Contratos REST](api-contracts.md).

En Compose no se expone Soporte directamente. El ítem de Postman que prueba el rechazo de un token público por Soporte no se ejecuta desde el anfitrión con esta topología. Karate verifica ese caso automáticamente en su propio entorno aislado.

## Construcción del portal por separado

Si solo necesitas navegar por la documentación, construye y ejecuta su imagen sin iniciar el backend ni configurar las claves de las aplicaciones:

```bash
docker build -f website/Dockerfile -t pichincha-documentacion .
docker run --rm -p 127.0.0.1:3000:8080 pichincha-documentacion
```

La configuración usa Docusaurus 3.10.2 y Node.js 22 dentro de la imagen. El build verifica el logotipo y utiliza la carpeta `docs/` como fuente única. Las dependencias directas tienen versiones fijas. El lockfile se debe generar y revisar en la primera instalación reproducible; no se ha certificado todavía esa resolución de dependencias.

## Publicación del portal en Heroku

La aplicación de Heroku contiene únicamente los archivos estáticos de Docusaurus. No requiere una base de datos ni las claves JWT. El sitio local mantiene el puerto 3000 y el acceso a Swagger; el portal remoto utiliza el puerto `PORT` asignado por la plataforma y omite el enlace a Swagger local.

La publicación desde el panel no requiere Docker ni Heroku CLI en el equipo que realiza el despliegue. El manifiesto npm de la raíz compila únicamente `website/` con Node.js 22; el proceso `web` sirve el sitio ya construido mediante Docusaurus.

1. Crea una aplicación Cedar en Heroku.
2. En Settings, selecciona el buildpack oficial `heroku/nodejs` y define la variable `DOCUSAURUS_URL` con la URL HTTPS asignada a la aplicación.
3. En Deploy, selecciona GitHub, conecta el repositorio `jozzhuve/reto-backend-pichincha` y escoge la rama `feature/reto-tecnico`.
4. En Manual deploy, selecciona Deploy Branch y espera a que concluya el build. Abre el portal con Open app.

Elige el plan de alojamiento en el panel. El portal no incluye el backend; la API de Experiencia y la base de datos permanecen en el entorno local certificado. La imagen de Docker también conserva un destino `heroku` para la publicación mediante Container Registry cuando se prefiera ese mecanismo.

## Certificación

El levantamiento de los contenedores no reemplaza los controles del backend. La imagen Maven ejecuta las pruebas de la configuración normal durante package. Karate, cobertura, análisis estático, vulnerabilidades y Gatling se ejecutan en un contenedor independiente definido en `compose.certification.yml`. Consulta los [gates de calidad](quality-gates.md).
