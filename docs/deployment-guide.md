---
title: Puesta en marcha
---

## Con Docker Compose

Para la evaluación local basta con Docker y Docker Compose v2. Las imágenes se encargan de compilar Java y de construir el sitio de documentación, por lo que no es necesario instalar Maven, Java o Node.js en el equipo anfitrión.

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

En Compose no se expone Soporte directamente. El ítem de Postman que prueba el rechazo de un token público por Soporte está pensado para el arranque local de las dos aplicaciones sin Docker. Karate verifica ese caso automáticamente en su propio entorno aislado.

## Ejecución sin Docker

Como alternativa, con Java 21 y Maven disponibles:

```bash
mvn -B package
java -jar support-api/target/support-api-1.0.0-SNAPSHOT-exec.jar
```

En otra terminal, utilizando las mismas variables requeridas, ejecuta:

```bash
java -jar experience-api/target/experience-api-1.0.0-SNAPSHOT-exec.jar
```

Los dos servicios se enlazan a loopback por defecto. En este modo se puede abrir también Swagger de Soporte en el puerto 8082.

## Construcción del portal por separado

Con Node.js 22, desde la raíz del repositorio:

```bash
cd website
npm install
npm run start
```

Para generar el sitio estático:

```bash
npm run build
```

El resultado queda en `website/build/`. Los scripts de inicio y compilación verifican el logotipo de referencia antes de incorporarlo a los archivos estáticos. El contenido se toma de la carpeta `docs/`, no de una copia adicional.

La configuración usa Docusaurus 3.10.2. Las dependencias directas tienen versiones fijas. El lockfile se debe generar y revisar en la primera instalación reproducible; no se ha certificado todavía esa resolución de dependencias.

## Certificación

El levantamiento de los contenedores no reemplaza los controles del backend. La imagen Maven ejecuta las pruebas de la configuración normal durante package. Karate, cobertura, análisis estático, vulnerabilidades y Gatling requieren los [gates de calidad](quality-gates.md).
