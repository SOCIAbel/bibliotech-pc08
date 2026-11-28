# Política de ramas y revisión — BiblioTech

## Ramas (Git Flow)

| Rama | Propósito | Quién escribe | Cómo se integra |
|---|---|---|---|
| `main` | Versión estable y desplegada en producción | Nadie directamente (protegida) | Solo por pull request desde `develop` (release) con CI en verde |
| `develop` | Integración de funcionalidades terminadas | Nadie directamente | Pull request desde `feature/*` con CI en verde |
| `feature/<tema>` | Un cambio acotado (p. ej. `feature/u2-integracion-continua`) | El autor | Se crea desde `develop` y vuelve a `develop` por PR |
| `hotfix/<tema>` | Corrección urgente en producción | El autor | Se crea desde `main`; PR a `main` y luego a `develop` |

Reglas:

1. Nunca se hace `push` directo a `main` ni a `develop`; todo cambio entra por pull request.
2. Una rama `feature/*` resuelve un solo tema y se borra después de integrarse.
3. Los commits siguen el formato `tipo: descripción` (`feat`, `fix`, `ci`, `cd`, `perf`, `docs`, `chore`).
4. Las versiones se marcan con etiquetas de versionado semántico `vMAYOR.MENOR.PARCHE` sobre `main` (p. ej. `v1.0.0`); la etiqueta publica las imágenes con esa versión.

## Protección de `main`

- Se exige pull request para integrar.
- Se exigen los checks del workflow **CI** en verde: `Backend · mvn verify + JaCoCo`, `Frontend · lint + ng test + build`, `SonarCloud · quality gate` y `Seguridad · escaneo de dependencias (Trivy)`.
- No se permite `force push` ni borrar la rama.

## Criterios para aprobar un pull request

Un PR se aprueba solo si cumple **todos** estos puntos (la plantilla `.github/pull_request_template.md` los muestra como lista de verificación):

1. **CI en verde**: compila, pasan las pruebas de la Unidad 1 (`mvn verify`, `ng test`) y la cobertura JaCoCo sigue ≥ 80 %.
2. **Quality gate de SonarCloud aprobado**: sin bugs ni vulnerabilidades nuevas, y los *security hotspots* revisados.
3. **Sin secretos** en el diff: contraseñas y tokens solo en GitHub Secrets o en `.env` (que no se versiona).
4. **Alcance acotado**: el PR hace lo que dice su título; nada de cambios no relacionados.
5. **Pruebas**: el código nuevo trae pruebas o el PR explica por qué no aplica.
6. **Documentación**: si cambia cómo se ejecuta o despliega, se actualiza el README o `docs/`.

El revisor deja comentarios concretos en el PR (qué revisó y qué pide cambiar) antes de aprobar.

> **Nota sobre el equipo:** este proyecto lo desarrolla un solo integrante. GitHub no permite que el autor apruebe su propio PR, así que la revisión se registra como comentario de revisión con la lista de verificación anterior. Si un compañero revisa el PR, su aprobación queda en el historial del PR.
