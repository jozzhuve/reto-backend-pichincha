# Architecture

## System context / container view (C4)

```mermaid
flowchart LR
    C[Client / Postman / Swagger] -->|HTTPS in production; bearer JWT| E[Experience API :8081]
    E -->|WebClient GET public/v2/users/id| G[GoREST external directory]
    E -->|WebClient + support-audience JWT| S[Support API :8082]
    S -->|R2DBC bound SQL| D[(H2 exchange rates and conversions)]
```

Two Spring Boot processes, one Maven repository. Common is a library, not a third service; acceptance-tests is test-only. Network and persistence responsibilities are not shared.

## Component view

```mermaid
flowchart TB
    subgraph Experience
        EC[ExperienceController] --> ES[ConversionService]
        EC --> EP[ExchangeGateway port]
        ES --> UP[UserDirectory port]
        ES --> EP
        UP -. implementation .-> GC[GoRestClient]
        EP -. implementation .-> SC[SupportClient]
        AC[AuthController] --> JWT[JWT issuer]
    end
    GC --> G[GoREST]
    SC -->|Internal bearer| IC
    subgraph Support
        IC[ExchangeController] --> SS[ExchangeService]
        SS --> M[Money and ConversionResult]
        SS --> PP[ExchangePort]
        PP -. implementation .-> R[ExchangeRepository]
        R --> H[(H2)]
    end
```

Application services depend on ports. Controllers adapt HTTP requests and responses. WebClient clients and R2DBC repository are outbound adapters. Common Money is an I/O-free monetary policy.

## Conversion sequence

```mermaid
sequenceDiagram
    actor Client
    participant Experience
    participant GoREST
    participant Support
    participant H2
    Client->>Experience: POST conversions, public JWT
    Experience->>Experience: Validate JWT and monetary pair
    Experience->>GoREST: GET /public/v2/users/{id}
    alt User found and response valid
        GoREST-->>Experience: Verified ID and name
        Experience->>Support: Conversion command and internal JWT
        Support->>H2: Find directed rate
        alt Rate exists and money is valid
            H2-->>Support: Exact rate snapshot
            Support->>Support: BigDecimal conversion and actor audit
            Support->>H2: Insert immutable conversion
            H2-->>Support: Persisted result
            Support-->>Experience: HTTP 201 + CONVERSION_SUCCESS
            Experience-->>Client: HTTP 201 + functional message
        else Missing or invalid rate or amount
            Support-->>Experience: HTTP 400 or 404
            Experience-->>Client: Functional error
        end
    else Missing user or provider failure
        GoREST-->>Experience: Error
        Experience-->>Client: HTTP 404, 502 or 504
    end
```

## Data ownership

```mermaid
erDiagram
    EXCHANGE_RATES {
        string source_currency PK
        string target_currency PK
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
        string source_currency
        string target_currency
        decimal applied_rate
        timestamp created_at
    }
```

There is intentionally no foreign key from historical conversions to mutable rates: the historical snapshot is stored directly. Each successful conversion and its audit are inserted in one statement. A rate update affects future conversions, not past ones. Retrieval is scoped to the authenticated actor. No conversion is retried automatically.

## Cross-cutting concerns

- Public and internal JWTs use separate externally provided HS256 secrets, expected issuer, single audience, matching scope, expiration and subject validation.
- Stateless bearer authentication, no session cookies. CSRF disabled because authentication uses bearer headers, not automatically attached cookies.
- BCrypt verification offloaded to a bounded elastic scheduler. No blocking production data access. Remote operations have a bounded configurable timeout.
- Stable Spanish application response codes; checked domain exception and unchecked application exception flow through the reactive error channel.
- Local-only demonstration; the two service endpoints should be private/internal as appropriate in production.
