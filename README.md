# BiblioTech V2 — PC08

[![CI](https://github.com/SOCIAbel/bibliotech-pc08/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/SOCIAbel/bibliotech-pc08/actions/workflows/ci.yml)
[![CD](https://github.com/SOCIAbel/bibliotech-pc08/actions/workflows/cd.yml/badge.svg)](https://github.com/SOCIAbel/bibliotech-pc08/actions/workflows/cd.yml)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=SOCIAbel_bibliotech-pc08&metric=alert_status)](https://sonarcloud.io/summary/overall?id=SOCIAbel_bibliotech-pc08&branch=main)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=SOCIAbel_bibliotech-pc08&metric=coverage)](https://sonarcloud.io/summary/overall?id=SOCIAbel_bibliotech-pc08&branch=main)

Sistema de gestión de préstamos de biblioteca (Spring Boot 4 + Angular 22 + PostgreSQL), con su **estrategia integral de pruebas** (Unidad 1) y su **pipeline CI/CD con contenedores** (Unidad 2).

**En producción (HTTPS):** https://bibliotech-sociabel.onrender.com · API: https://bibliotech-sociabel-api.onrender.com/api/libros
(plan gratuito de Render: si nadie la usa por 15 min se duerme y la primera petición tarda ~1 min en despertarla).

## Pipeline CI/CD (Unidad 2)

```
feature/* ──PR──► develop ──PR (release)──► main ──etiqueta vX.Y.Z
   │                 │                        │
   └── ci.yml ───────┴── ci.yml ──────────────┴── cd.yml: CI completo → imágenes GHCR → Render (HTTPS)
```

| Etapa | Herramienta | Archivo |
|---|---|---|
| Flujo de ramas y revisión | Git Flow + pull requests, `main` protegida | `docs/politica-ramas.md` |
| Compilar y probar | GitHub Actions (`mvn verify`, `ng test`, caché Maven/npm) | `.github/workflows/ci.yml` |
| Cobertura y análisis estático | JaCoCo + SonarCloud (quality gate) | `sonar-project.properties` |
| Escaneo de dependencias | Trivy | `docs/seguridad/escaneo-dependencias.md` |
| Contenedores | Dockerfile multi-stage (backend y frontend) + Docker Compose | `backend/Dockerfile`, `frontend/Dockerfile`, `docker-compose.yml` |
| Publicación de imágenes | GitHub Container Registry, versionado semántico | `.github/workflows/cd.yml` |
| Despliegue | Render (blue-green, HTTPS) | `render.yaml`, `docs/estrategia-entrega.md` |
| Rendimiento | Apache JMeter | `performance/`, `.github/workflows/rendimiento.yml` |

Imágenes: `ghcr.io/sociabel/bibliotech-backend:<versión>` y `ghcr.io/sociabel/bibliotech-frontend:<versión>`.

### Secretos y perfiles

- Ningún secreto vive en el repositorio. En **GitHub Secrets** están `SONAR_TOKEN`, `RENDER_DEPLOY_HOOK_BACKEND` y `RENDER_DEPLOY_HOOK_FRONTEND`. Localmente, las contraseñas van en `.env`, que está en `.gitignore`; solo se versiona `.env.example`.
- Perfiles de Spring: `dev` (PostgreSQL local, SQL visible), `prod` (contenedores y nube, todo por variables de entorno), `test` y `e2e` (H2 en memoria para pruebas).

### Seguridad (OWASP A01, A02, A03, A05, A10)

- **Control de acceso (Spring Security, HTTP Basic, sin estado):** el catálogo (`GET /api/libros`) es público. `ASISTENTE` consulta estudiantes y préstamos y registra préstamos y devoluciones. Solo `BIBLIOTECARIO` registra libros y estudiantes. Cualquier otra ruta se deniega.
- **Cuentas:** usuarios `bibliotecario` y `asistente`. Sus claves se configuran con las variables `BIBLIOTECARIO_CLAVE` y `ASISTENTE_CLAVE` (en `.env` o en el panel de Render; mínimo 12 caracteres). Sin clave, la cuenta no se crea y la API solo permite consultar el catálogo.
- En la aplicación, el personal inicia sesión arriba a la derecha.
- Informe: `docs/Informe_Seguridad_OWASP_BiblioTech.pdf`.

## Estructura

```
bibliotech-pc08/
├── backend/                 Spring Boot
│   └── src/
│       ├── main/java/upeu/bibliotech_v2/   controller, service, repository, model, exception, dto
│       └── test/java/upeu/bibliotech_v2/
│           ├── unitarias/   JUnit 5 (RN-01, RN-02) + camino básico (RN-03, RN-04)
│           ├── mockito/     PrestamoService con @Mock / @InjectMocks
│           └── integracion/ @WebMvcTest (LibroControllerIT) y @SpringBootTest (PrestamoFlujoIT)
├── frontend/                Angular
│   └── src/app/
│       ├── libros/          Pantalla 1 /libros    + libros.spec.ts, libro.service.spec.ts
│       └── prestamos/       Pantalla 2 /prestamos + prestamos.spec.ts, prestamo.service.spec.ts
├── e2e/                     Cypress (flujos 1, 2 y 3) y Newman
├── postman/                 coleccion.json y entorno.json
├── docs/                    informe PDF, camino básico, grafos, casos de prueba (Excel), capturas
└── database/init.sql        esquema y datos iniciales de PostgreSQL
```

## Reglas de negocio y API

| Regla | Endpoint | Respuestas |
|---|---|---|
| RN-01 Registrar libro (ISBN obligatorio y único, título y autor obligatorios, ejemplares ≥ 0) | `GET /api/libros`, `GET /api/libros/{id}`, `POST /api/libros` | 200, 201, 400, 404, 409 |
| RN-02 Registrar estudiante (DNI obligatorio y único, nombre obligatorio, estado inicial ACTIVO) | `GET/POST /api/estudiantes` | 200, 201, 400, 409 |
| RN-03 Registrar préstamo (libro existe, ejemplares > 0, estudiante ACTIVO, máx. 3 activos) | `GET/POST /api/prestamos` | 201, 404, 409 |
| RN-04 Devolver libro (préstamo existe y está ACTIVO) | `PUT /api/prestamos/{id}/devolucion` | 200, 404, 409 |

El estado del libro no se guarda: se calcula (`DISPONIBLE` si ejemplares > 0, si no `NO DISPONIBLE`). Los errores devuelven `{"mensaje": "..."}`.

## Entorno

- Java 21+ y Maven 3.9 (backend)
- Node.js 22+ y npm (frontend, Cypress y Newman)
- PostgreSQL 17 o Docker solo para el despliegue normal; **las pruebas no lo necesitan** (usan H2 en memoria).

## Comandos de revisión

Backend (desde `backend/`):

```bash
mvn test      # unitarias + camino básico + Mockito
mvn verify    # + integración (@WebMvcTest, @SpringBootTest) + reporte JaCoCo y umbral del 80 %
```

Reporte de cobertura: `backend/target/site/jacoco/index.html`.

Frontend (desde `frontend/`):

```bash
npm ci
ng test --watch=false --code-coverage
```

E2E y API: requieren la aplicación levantada. Sin Docker, el backend puede usar el perfil `e2e` (H2 con datos de ejemplo):

```bash
# terminal 1 — backend en :8080
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=e2e
# terminal 2 — frontend en :4200 (proxy /api -> :8080)
cd frontend && npm start
# terminal 3 — Cypress y Newman
cd e2e && npm ci
npx cypress run
npx newman run ../postman/coleccion.json      # o, con newman global: newman run postman/coleccion.json (desde la raíz)
```

## Ejecución con Docker Compose

```bash
cp .env.example .env        # y define POSTGRES_PASSWORD, BIBLIOTECARIO_CLAVE y ASISTENTE_CLAVE
docker compose up -d --build
docker compose ps           # db, backend y frontend en estado running
```

Frontend: `http://localhost:4200` · API: `http://localhost:8080/api/libros`. Para detener: `docker compose down` (agrega `-v` para borrar los datos).

Imágenes publicadas: `docker pull ghcr.io/sociabel/bibliotech-backend:v1.0.0` y `docker pull ghcr.io/sociabel/bibliotech-frontend:v1.0.0`.

> En Windows, Docker Desktop necesita el componente **Plataforma de máquina virtual** (`wsl --install --no-distribution` como administrador y reiniciar).

## Documentación

- Informe del producto: `docs/Informe_Estrategia_Pruebas_BiblioTech.pdf`
- Informe de seguridad OWASP: `docs/Informe_Seguridad_OWASP_BiblioTech.pdf`
- Camino básico (grafos, V(G), caminos): `docs/camino-basico.md`
- Casos de prueba RN-01 / RN-02: `docs/casos-prueba-RN01-RN02.xlsx`
- Capturas de evidencia: `docs/capturas/`
