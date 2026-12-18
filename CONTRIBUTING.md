# Guía de desarrollo

El objetivo del repositorio es resolver el reto de conversión de moneda con dos servicios que puedan ejecutarse por separado. Los cambios se hacen en la rama de trabajo autorizada y se revisan antes de integrarlos a la rama principal.

## Criterios técnicos

- Experiencia valida al usuario y coordina las llamadas; Soporte administra los tipos de cambio, calcula la conversión y persiste los registros. Solo Soporte tiene acceso a H2.
- Los casos de uso dependen de puertos, no de implementaciones de HTTP ni de persistencia. El código de aplicación mantiene programación reactiva con WebFlux, Reactor, WebClient y R2DBC.
- Los cálculos utilizan BigDecimal y precisión ISO 4217. Los contratos son inmutables y los errores tienen códigos funcionales. Las validaciones monetarias usan una excepción checked; los errores de aplicación usan una unchecked.
- La auditoría conserva quién solicitó la operación, el usuario validado, los importes, la tasa original y la fecha UTC. Una actualización de la tasa no modifica una conversión registrada.
- Las claves JWT son distintas para cada servicio; no se versionan credenciales reales, claves de firma, tokens, bases de datos ni reportes generados. La cuenta de demostración de Compose es pública y exclusiva de la evaluación local.
- Las clases, constructores y métodos Java se documentan con JavaDoc en español. Los comentarios del código, incluidas las pruebas, también se escriben en español; los nombres de clases, métodos y variables se mantienen en inglés. Los tests deben incluir casos favorables y negativos, y no se reducen los umbrales ni se eliminan pruebas para superar un control.
- La documentación vive en `docs/`. Docusaurus la publica sin duplicar archivos. Si cambia una regla de negocio o un endpoint, se actualiza su contrato y su trazabilidad.
- Antes de entregar se ejecutan los gates `quality`, `karate`, `security`, `load` y `release` definidos en `scripts/run_backend_tests.sh`, mediante `compose.certification.yml`. Los resultados se sustentan con los reportes, no con la sola presencia de las configuraciones.

## Referencia del perfil de calidad

El perfil se tomó de PUKLLAY Core (commit `9dd56fa6e292fa491f5a4bdc127ec2dc70ba3965`) y se ajustó al reactor Maven del reto. Se conservan las reglas y los umbrales aplicables; no se copian supresiones de otros dominios.

## Convenciones de entrega

Se conserva la rama principal sin código de evaluación hasta la revisión correspondiente. Los cambios son acotados, verificables y sin secretos. Los mensajes de commit se escriben en español, describiendo el cambio de forma concreta y sin prefijos. Si un control no puede ejecutarse, se registra como no certificado.
