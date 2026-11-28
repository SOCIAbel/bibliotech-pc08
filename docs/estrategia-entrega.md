# Estrategia de entrega de BiblioTech

## Decisión: blue-green

| Estrategia | ¿Sirve para BiblioTech? | Motivo |
|---|---|---|
| Rolling | No aporta | Reemplaza réplicas de a poco, pero en el plan gratuito de Render cada servicio tiene **una sola instancia**: no hay réplicas que rotar. |
| Canary | No es posible | Requiere repartir un % del tráfico entre dos versiones; Render no ofrece división de tráfico, y con pocos usuarios (una biblioteca) el canario no daría datos significativos. |
| **Blue-green** | **Sí (elegida)** | Render despliega la versión nueva (*green*) en una instancia aparte mientras la actual (*blue*) sigue atendiendo. Solo cuando la nueva responde al *health check* `GET /api/libros` cambia el tráfico y apaga la anterior. Si la nueva no arranca, el tráfico nunca sale de *blue*. |

Por qué encaja: BiblioTech es un sistema pequeño con una sola instancia por servicio, donde lo importante es **no cortar el servicio durante el despliegue** y **volver atrás rápido**. Blue-green consigue las dos cosas sin infraestructura adicional.

## Cómo se aplica

1. Un PR se integra en `main` (o se crea la etiqueta `vX.Y.Z`).
2. `cd.yml` vuelve a correr todo el CI. Si algo falla, no se publica ni se despliega nada.
3. Se publican las imágenes **inmutables** `ghcr.io/sociabel/bibliotech-backend:<versión>` y `bibliotech-frontend:<versión>` (`vX.Y.Z` o `sha-<commit>`).
4. El job `Desplegar en Render` llama a los *deploy hooks* indicando la imagen exacta (`imgURL`).
5. Render levanta *green*, espera a que `/api/libros` responda y recién entonces cambia el tráfico.
6. El workflow verifica por HTTPS que `<URL del frontend>/api/libros` responde, es decir, que el frontend consume al backend desplegado.

## Rollback

| Situación | Qué pasa / qué se hace | Tiempo aproximado |
|---|---|---|
| La versión nueva no arranca o falla el health check | Automático: Render no cambia el tráfico y *blue* sigue en servicio | 0 (sin corte) |
| La versión nueva arranca pero tiene un error funcional | Actions → **CD** → *Run workflow* con `version = v1.0.0` (la anterior). El job despliega esa imagen ya publicada, **sin recompilar** | 2–4 min |
| Alternativa manual | En el panel de Render, *Events* → **Rollback** al despliegue anterior | 1–2 min |
| Corrección definitiva | `hotfix/*` desde `main`, PR, nueva etiqueta `vX.Y.Z+1` | Según el error |

Condición para que el rollback sea seguro: los cambios de base de datos deben ser **compatibles hacia atrás** (solo agregar tablas o columnas, nunca renombrar ni borrar en la misma versión), porque *blue* y *green* comparten la misma base PostgreSQL. Con `ddl-auto=update` Hibernate solo agrega columnas, así que una versión anterior sigue funcionando sobre el esquema nuevo.

## Versionado

- Versionado semántico `vMAYOR.MENOR.PARCHE` con etiquetas de Git sobre `main`. La primera versión estable es `v1.0.0`.
- Cada etiqueta publica `vX.Y.Z`, `X.Y.Z`, `X.Y` y `latest`; cada integración en `main` publica además `sha-<commit>`.
- Las imágenes son inmutables: una versión publicada no se sobrescribe, y por eso sirve para volver atrás.
