# Test and quality matrix

| Layer | Test class / file | Covered behaviors |
|---|---|---|
| Domain | MoneyTest | Conversion, rounding, invalid pair, unsupported currency, amount precision, nonpositive rate |
| Common | ApiErrorHandlerTest, JwtTokensTest, SecurityConfigTest | Functional errors, sanitized fallback, signature/issuer/audience, expiration and protected HTTP route |
| Experience | ConversionServiceTest | Verified beneficiary and authenticated actor propagation; invalid pair and missing customer short-circuit |
| Experience | GoRestClientTest, SupportClientTest | Successful remote contracts, known business failures, unavailable/invalid payload and timeout mapping |
| Experience integration | ExperienceApiTest | Login, invalid credentials/token, authenticated routes and bean validation |
| Support integration | SupportApiTest | R2DBC H2 create, search, update, duplicate, conversion history, authorization and errors |
| Architecture | ExperienceArchitectureTest, SupportArchitectureTest | No cross-service implementation coupling; persistence ownership and use-case ports |
| Functional | exchange.feature | Actual HTTP flow through both applications, success and error outlines, authentication, historical rate and audit ownership |
| Load | ConversionSimulation | Concurrent successful conversions and reads, HTTP/content checks, p95 and failure assertions |

Run `quality`, `karate`, `security`, `release` and `load` as documented. Tests use generated in-memory credentials. Reports are generated locally and ignored by Git.

## Status
All test definitions and gate configurations are implemented. No Maven, SCA or Gatling execution result is asserted by this document.
