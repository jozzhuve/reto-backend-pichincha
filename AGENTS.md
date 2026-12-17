# Engineering contract

The repository implements the Pichincha backend interview challenge. The provided challenge defines functional scope. README and architecture ADRs document explicit design decisions.

- Keep experience and support independently executable. Only support may access H2. Application services depend on ports, not concrete HTTP or persistence adapters.
- Maintain end-to-end nonblocking production I/O (WebFlux, Reactor, R2DBC, WebClient). Blocking test lifecycle operations must not run on application event loops.
- Use immutable DTOs, BigDecimal, ISO 4217 precision, functional error codes, checked monetary validation exceptions and unchecked application failures.
- Audit the authenticated requester, verified external user, amount, exact applied rate and UTC timestamp. Preserve history after rate updates.
- Externalize credentials and JWT keys. Separate public and support audiences/keys. Never commit real secrets, generated reports, H2 databases or test tokens.
- Document Java types, constructors and methods with Javadoc. Preserve deterministic success, validation, security and failure tests; do not weaken gates or suppress unresolved defects.
- Use the official scripts: quality, karate, security, load and release. Quality thresholds are inherited from PUKLLAY Core; record any evidence-backed change in an ADR.
- Keep changes on the explicitly authorized branch. Report gate outcomes based on actual execution evidence, including any blocker.
