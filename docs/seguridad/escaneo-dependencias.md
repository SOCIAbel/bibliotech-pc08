# Escaneo de dependencias del backend

- **Herramienta:** Trivy (Aqua Security), job `Seguridad · escaneo de dependencias (Trivy)` del workflow `ci.yml`.
- **Qué analiza:** el jar ejecutable del backend (`mvn package`), es decir, todas las dependencias directas y transitivas que van a producción.
- **Categoría OWASP:** A06:2021 *Vulnerable and Outdated Components* (componentes vulnerables y desactualizados).
- **Regla del pipeline:** el job falla si hay alguna vulnerabilidad **CRITICAL** con corrección publicada. El reporte completo (todas las severidades) queda como artefacto `trivy-backend` y en el resumen de la ejecución.

## Resultado inicial (ejecución 46173443544, PR #1): 11 hallazgos

| # | Dependencia | CVE | Severidad | Versión instalada | Versión corregida | Riesgo para BiblioTech | Acción |
|---|---|---|---|---|---|---|---|
| 1 | tomcat-embed-core | CVE-2026-65182 | CRITICAL | 11.0.24 | 11.0.25 | Evasión de restricciones de seguridad por control de acceso incorrecto | Actualizar a 11.0.25 (`tomcat.version`) |
| 2 | tomcat-embed-core | CVE-2026-65637 | CRITICAL | 11.0.24 | 11.0.25 | Validación de entrada en HTTP/2 que permite saltar el modo estricto | Ídem #1 |
| 3 | tomcat-embed-core | CVE-2026-65905 | CRITICAL | 11.0.24 | 11.0.25 | Evasión de autenticación DIGEST por repetición | Ídem #1 (BiblioTech no usa DIGEST, pero la librería va en el jar) |
| 4 | tomcat-embed-core | CVE-2026-68525 | CRITICAL | 11.0.24 | 11.0.25 | Acceso no autorizado vía autenticación FORM | Ídem #1 |
| 5 | jackson-core | CVE-2026-89407 | HIGH | 3.1.5 | 3.1.7 | Denegación de servicio por backtracking de expresiones regulares | Actualizar Jackson a 3.1.7 (`jackson-bom.version`) |
| 6 | jackson-core | CVE-2026-89425 | HIGH | 3.1.5 | 3.1.7 | DoS por crecimiento ilimitado de buffer con tokens mal formados | Ídem #5 |
| 7 | jackson-databind | CVE-2026-68497 | HIGH | 3.1.5 | 3.1.6 | DoS de CPU al parsear números sin límite (la API recibe JSON) | Ídem #5 |
| 8 | jackson-databind | CVE-2026-91776 | HIGH | 3.1.5 | 3.1.7 | DoS por crecimiento ilimitado de caché de deserializadores | Ídem #5 |
| 9 | jackson-databind | CVE-2026-91777 | HIGH | 3.1.5 | 3.1.7 | DoS por resolución cuadrática de referencias | Ídem #5 |
| 10 | jackson-databind | CVE-2026-19032 | MEDIUM | 3.1.5 | 3.1.6 | Resolución de esquemas URI no controlada al deserializar `Path` | Ídem #5 |
| 11 | jackson-databind | CVE-2026-83557 | MEDIUM | 3.1.5 | 3.1.6 | Path traversal por validación de tipos incompleta | Ídem #5 |

**Causa:** Spring Boot 4.0.8 (versión del proyecto base) fija Tomcat 11.0.24 y Jackson 3.1.5.

**Corrección (commit 6c7cb4f):** se sobrescriben las versiones administradas por Spring Boot en `backend/pom.xml`:

```xml
<tomcat.version>11.0.25</tomcat.version>
<jackson-bom.version>3.1.7</jackson-bom.version>
```

Se comprobó con `mvn dependency:tree` que resuelven `tomcat-embed-core 11.0.25` y `jackson-core/databind 3.1.7`, y que `mvn verify` (47 pruebas y JaCoCo ≥ 80 %) sigue en verde.

## Resultado después de la corrección (ejecución 46173974396): 0 hallazgos

```
┌──────────────────────────────────┬──────┬─────────────────┐
│              Target              │ Type │ Vulnerabilities │
├──────────────────────────────────┼──────┼─────────────────┤
│ bibliotech_v2-0.0.1-SNAPSHOT.jar │ jar  │        0        │
└──────────────────────────────────┴──────┴─────────────────┘
```

## Medidas para que no se repita

1. El escaneo corre en **cada push y PR**: una dependencia vulnerable nueva rompe el pipeline antes de llegar a `main`.
2. Cuando Spring Boot publique una versión que ya traiga Tomcat ≥ 11.0.25 y Jackson ≥ 3.1.7, se actualizará el `parent` y se quitarán las dos propiedades, para no quedarse fijos en versiones viejas.
3. La imagen del backend corre como usuario sin privilegios y solo con el JRE, lo que reduce el impacto de una vulnerabilidad futura.
