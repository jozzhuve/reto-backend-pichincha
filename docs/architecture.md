---
title: Arquitectura
---

## Vista general

Se optó por dos aplicaciones Spring Boot ejecutables de manera independiente. No era necesario incorporar un gateway, un broker de mensajes ni una tercera API para atender este reto.

```mermaid
flowchart LR
    C["Cliente / Postman"] -->|"HTTP + JWT"| E["API de Experiencia · 8081"]
    E -->|"WebClient · consulta de usuario"| G["GoREST"]
    E -->|"WebClient + JWT interno"| S["API de Soporte · 8082"]
    S -->|"R2DBC · SQL parametrizado"| D[("H2 · tasas y conversiones")]
    C -.->|"Consulta de documentación"| W["Docusaurus · 3000"]
```

Experiencia no conoce la base de datos. Soporte concentra el cálculo monetario y la persistencia. Docusaurus publica documentos estáticos y no participa en ninguna operación de cambio.

## Componentes

```mermaid
flowchart TB
    subgraph E["Experiencia"]
        EC["ExperienceController"] --> ES["ConversionService"]
        EC --> EP["ExchangeGateway"]
        ES --> UP["UserDirectory"]
        ES --> EP
        UP -.-> GC["GoRestClient"]
        EP -.-> SC["SupportClient"]
        AC["AuthController"] --> JT["JwtTokens"]
    end
    GC --> G["GoREST"]
    SC -->|"JWT de soporte"| IC
    subgraph S["Soporte"]
        IC["ExchangeController"] --> SS["ExchangeService"]
        SS --> M["Money / ConversionResult"]
        SS --> PP["ExchangePort"]
        PP -.-> R["ExchangeRepository"]
        R --> H[("H2")]
    end
```

Las interfaces `UserDirectory`, `ExchangeGateway` y `ExchangePort` funcionan como puertos. Sus adaptadores concretos encapsulan HTTP o persistencia. Así, cambiar un proveedor externo o el motor de base de datos no exige trasladar esa lógica al controlador.

El módulo `common` comparte los contratos, las reglas monetarias y componentes de seguridad. Es una biblioteca, no una aplicación adicional. El módulo `acceptance-tests` solo se utiliza en las pruebas.

## Secuencia de conversión

```mermaid
sequenceDiagram
    actor Cliente
    participant E as Experiencia
    participant G as GoREST
    participant S as Soporte
    participant D as H2
    Cliente->>E: POST /api/v1/conversions + JWT
    E->>E: Validar autenticación, solicitud y monedas
    E->>G: Consultar usuario por ID
    alt Usuario encontrado y respuesta válida
        G-->>E: Identificador y nombre
        E->>S: Orden de conversión + JWT interno
        S->>D: Buscar tasa del par
        alt Tasa disponible e importe válido
            D-->>S: Tasa
            S->>S: Calcular, redondear y preparar auditoría
            S->>D: Insertar conversión
            D-->>S: Registro guardado
            S-->>E: 201 CONVERSION_SUCCESS
            E-->>Cliente: Resultado y mensaje funcional
        else Falta la tasa o el importe no es válido
            S-->>E: Error 400 o 404
            E-->>Cliente: Código y mensaje funcional
        end
    else Usuario inexistente o error del proveedor
        G-->>E: Error de consulta
        E-->>Cliente: 404, 502 o 504
    end
```

El resultado se registra antes de responder al cliente. La tasa aplicada queda almacenada con la conversión. No se reintentan automáticamente las operaciones de escritura, porque un timeout no garantiza que la operación no haya llegado a persistirse.

## Distribución local con Docker

```mermaid
flowchart LR
    B["Navegador / cliente local"] -->|"127.0.0.1:3000"| W["Documentación / Nginx"]
    B -->|"127.0.0.1:8081"| E["Experiencia"]
    E -->|"Red backend interna"| S["Soporte · 8082"]
    E -->|"Red edge · salida HTTPS"| G["GoREST"]
    S --> V[("Volumen exchange-data")]
    V --- H["Archivo H2"]
```

Soporte no publica un puerto hacia el equipo anfitrión. Experiencia pertenece a la red interna y a una segunda red con salida hacia GoREST. La documentación tiene su propia red y no recibe claves de las APIs.

La [guía de ejecución](deployment-guide.md) explica cómo arrancar los servicios y verificar su estado. La [guía de seguridad](security-design.md) describe las limitaciones de este entorno local.
