---
title: Seguridad
---

## Autenticación

La API de Experiencia expone `POST /auth/token` para autenticar una cuenta configurada localmente. La contraseña se recibe por configuración externa y se almacena como hash BCrypt dentro de la aplicación. El JWT emitido tiene una duración de 15 minutos y audiencia `experience`.

Cada llamada de Experiencia a Soporte lleva un JWT diferente, firmado con una segunda clave, de audiencia `support` y duración de un minuto. El subject corresponde al solicitante autenticado originalmente.

```mermaid
sequenceDiagram
    actor C as Cliente
    participant E as Experiencia
    participant S as Soporte
    C->>E: POST /auth/token
    E-->>C: JWT con audiencia experience
    C->>E: Solicitud + JWT público
    E->>E: Verificar firma, claims y autoridad
    E->>S: Solicitud + JWT de soporte
    S->>S: Verificar firma, claims y autoridad interna
    S-->>E: Resultado
    E-->>C: Resultado de la operación
```

## Separación de identidades

No se usa un identificador enviado en el JSON como identidad del solicitante. El usuario del negocio se verifica en GoREST y el solicitante se obtiene del subject del token. Soporte protege también la consulta del histórico mediante ese subject.

Las APIs validan firma, emisor, audiencia, expiración y presencia de un subject válido. La autorización requiere la autoridad de scope correspondiente. Un JWT público no es válido para acceder directamente a Soporte.

## Rutas y red

| Superficie | Protección |
|---|---|
| Operaciones REST de Experiencia | JWT de audiencia experience |
| Operaciones REST de Soporte | JWT de audiencia support |
| Login | Credenciales de la cuenta de demostración |
| Swagger y OpenAPI | Accesibles en el entorno local |
| Actuator health | Público, devuelve solo el estado general |
| Otros endpoints Actuator | No expuestos en la configuración |
| Documentación | Contenido estático local, sin acceso a credenciales |

Docker publica únicamente los puertos 8081 y 3000 en loopback. Soporte permanece en la red interna; no se publica el puerto 8082. Las imágenes finales de Java utilizan un usuario sin privilegios y el servidor de documentación emplea la imagen no privilegiada de Nginx.

Docker genera las claves JWT a partir de 32 bytes obtenidos de `/dev/urandom` y codificados en Base64. Soporte conserva su clave interna en un volumen exclusivo; Experiencia lo monta en modo de solo lectura y genera su propia clave en cada arranque. Los tokens públicos emitidos antes de reiniciar Experiencia dejan de ser válidos. Se permite proporcionar claves distintas por configuración externa. No se incluyen claves ni contraseñas reales en Git ni en la imagen; la cuenta conocida de demostración es únicamente para evaluación local.

No se utilizan cookies de sesión. La protección CSRF se deshabilita en esta configuración de autenticación por bearer token; no se trata de un mecanismo de autenticación basado en cookies.

## Límites del diseño

Este entorno está destinado a una evaluación local. Las dos APIs se comunican por HTTP dentro de Docker; en producción se requeriría una estrategia de TLS y de identidad entre servicios. También serían necesarios un proveedor de identidad administrado, roles separados para mantener tasas, un gestor de secretos, políticas de red y controles de operación.

No se afirma que la implementación cumpla políticas internas del banco ni requisitos regulatorios de producción. El análisis de dependencias y el resto de controles se ejecutan mediante los [gates de calidad](quality-gates.md).
