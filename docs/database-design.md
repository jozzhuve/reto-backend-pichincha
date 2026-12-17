---
title: Modelo de datos
---

H2 es propiedad de la API de Soporte. El esquema se inicializa mediante `support-api/src/main/resources/schema.sql`. No se utiliza una segunda base de datos ni una conexión desde Experiencia.

## Modelo lógico

```mermaid
erDiagram
    EXCHANGE_RATES {
        char source_currency PK
        char target_currency PK
        decimal rate
        string updated_by
        timestamp updated_at
    }
    CONVERSIONS {
        string id PK
        long user_id
        string user_name
        string requested_by
        decimal initial_amount
        decimal final_amount
        char source_currency
        char target_currency
        decimal applied_rate
        timestamp created_at
    }
```

### exchange_rates

| Campo | Tipo SQL | Uso |
|---|---|---|
| source_currency | CHAR(3) | Moneda de origen |
| target_currency | CHAR(3) | Moneda de destino |
| rate | DECIMAL(16,8) | Tasa positiva |
| updated_by | VARCHAR(200) | Último solicitante que modificó la tasa |
| updated_at | TIMESTAMP WITH TIME ZONE | Fecha de la última modificación |

La clave primaria está formada por las dos monedas. La restricción de unicidad protege contra registros duplicados, incluso si llegan solicitudes concurrentes.

### conversions

| Campo | Tipo SQL | Uso |
|---|---|---|
| id | VARCHAR(36) | Identificador UUID |
| user_id | BIGINT | Usuario consultado en GoREST |
| user_name | VARCHAR(200) | Nombre verificado |
| requested_by | VARCHAR(200) | Solicitante autenticado |
| initial_amount | DECIMAL(24,4) | Importe original |
| final_amount | DECIMAL(24,4) | Importe convertido |
| source_currency | CHAR(3) | Origen |
| target_currency | CHAR(3) | Destino |
| applied_rate | DECIMAL(16,8) | Tasa utilizada en esta operación |
| created_at | TIMESTAMP WITH TIME ZONE | Fecha UTC de la conversión |

El índice `idx_conversions_actor` se utiliza sobre el solicitante. El histórico conserva la tasa utilizada sin depender de la tasa vigente. Por eso no hay una clave foránea que obligue a consultar el registro mutable para reconstruir una conversión anterior.

## Persistencia y auditoría

La aplicación toma una tasa, calcula el importe y registra los datos funcionales en una sola fila. Si después cambia la tasa, los importes guardados y el valor aplicado permanecen iguales.

El esquema define restricciones para tasas positivas, importes iniciales positivos, importes finales no negativos y pares de monedas diferentes. Las consultas de la aplicación utilizan parámetros enlazados mediante DatabaseClient.

## Entorno local

Docker monta el volumen `exchange-data` en `/data` del servicio de Soporte. El archivo H2 está configurado en esa ruta y permanece al recrear los contenedores mientras se conserve el volumen.

Las pruebas utilizan bases H2 en memoria aisladas. No dependen de los datos de demostración ni modifican el volumen del entorno Docker.
