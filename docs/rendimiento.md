# Pruebas de rendimiento con JMeter

- **Plan:** `performance/bibliotech-carga.jmx` (Apache JMeter 5.6.3).
- **Cómo se ejecuta:** workflow `Rendimiento (JMeter)`. Levanta PostgreSQL y el backend con `docker compose`, corre el plan sin interfaz (`jmeter -n`) y publica el reporte HTML y el `.jtl` como artefacto. También se puede correr en local:
  `jmeter -n -t performance/bibliotech-carga.jmx -Jusuarios=50 -Jiteraciones=20 -l resultados.jtl -e -o reporte`
- **Resumen:** `performance/resumen.py` calcula muestras, promedio, mediana, p90, p95, máximo, % de error y req/s por endpoint. El job falla si el error global supera el 1 % o si falla la verificación de stock.

## Escenario

| Elemento | Valor |
|---|---|
| Usuarios concurrentes | 50 (rampa de 10 s) |
| Iteraciones por usuario | 20 → 1000 iteraciones |
| Cada iteración | `GET /api/libros` → `POST /api/estudiantes` → **`POST /api/prestamos`** → `PUT /api/prestamos/{id}/devolucion` |
| Preparación | un libro con 100 000 ejemplares (para no agotar el stock) |
| Verificación final | como cada préstamo se devuelve, el stock debe volver exactamente a 100 000 |
| Aserciones | códigos 200/201 en cada petición y stock final = inicial |

La devolución está en el plan para respetar la regla RN-03 (máximo 3 préstamos activos por estudiante) y para poder comprobar la consistencia del stock.

## Resultados

### Ejecución 1 (46175588761): falla del propio plan

`POST /api/prestamos` dio 100 % de error. El script Groovy que compartía el id del libro no corrió, porque Groovy 3 (incluido en JMeter 5.6.3) no soporta el Java 25 del runner. **Acción:** se reemplazó por la función nativa `__setProperty`, JMeter corre con Java 17 y el paso de resumen usa `pipefail` (antes el `| tee` ocultaba el código de error).

### Ejecución 2 (46175928175): defecto real de concurrencia

| Endpoint | Muestras | Prom. (ms) | p90 | p95 | Máx. | % error |
|---|---|---|---|---|---|---|
| GET /api/libros | 1000 | 4 | 10 | 11 | 25 | 0,00 % |
| POST /api/prestamos | 1000 | 7 | 17 | 20 | 91 | 0,00 % |
| PUT …/devolucion | 1000 | 5 | 12 | 15 | 32 | 0,00 % |
| **Verificación de stock** | 1 | — | — | — | — | **100 %**: esperado 100 000, **encontrado 99 953** |

Todas las respuestas HTTP fueron correctas, pero **se perdieron 47 actualizaciones de stock**. Dos peticiones concurrentes leían el mismo `ejemplares_disponibles`, cada una le restaba o sumaba 1 y la segunda en guardar sobrescribía a la primera (*lost update*). Con un solo usuario, o en las pruebas unitarias, el defecto no aparece.

**Acción:**

1. `LibroRepository.buscarParaActualizar` y `PrestamoRepository.buscarParaActualizar` con `@Lock(PESSIMISTIC_WRITE)`, es decir, `SELECT … FOR UPDATE` en PostgreSQL.
2. `registrarPrestamo()` y `devolverLibro()` usan esas consultas. Las relaciones de `Prestamo` pasan a `LAZY` para que el libro se lea recién con el bloqueo y con datos frescos.
3. Prueba de regresión `PrestamoFlujoIT.concurrenciaNoPierdeEjemplares`: 10 hilos × 20 préstamos y devoluciones. Sin el bloqueo falla (1004 en vez de 1000); con el bloqueo pasa.

### Ejecución 3 (46176290540): después de la corrección

| Endpoint | Muestras | Prom. (ms) | Mediana | p90 | p95 | Máx. | % error | Req/s |
|---|---|---|---|---|---|---|---|---|
| GET /api/libros | 1000 | 3 | 2 | 7 | 9 | 20 | 0,00 % | 98,0 |
| POST /api/estudiantes | 1000 | 5 | 3 | 9 | 12 | 37 | 0,00 % | 98,0 |
| **POST /api/prestamos** | 1000 | 9 | 4 | 24 | 29 | 83 | 0,00 % | 98,0 |
| PUT …/devolucion | 1000 | 9 | 4 | 23 | 28 | 49 | 0,00 % | 98,0 |
| **Verificación de stock** | 1 | 3 | — | — | — | — | **0,00 %** (100 000) | — |

**Total:** 4002 peticiones en 10,2 s, error global 0,00 %.

## Interpretación

- Con 50 usuarios concurrentes, **`GET /api/libros` responde en 9 ms (p95)** y **`POST /api/prestamos` en 29 ms (p95)**, muy por debajo de un objetivo razonable de 500 ms para una biblioteca.
- El bloqueo cuesta unos 9 ms en el p95 de préstamos y devoluciones, porque las operaciones sobre **el mismo libro** ahora se ejecutan en fila. Es el precio de un stock correcto. Con préstamos repartidos entre distintos libros, la espera es menor.
- El cuello de botella posible a futuro es `GET /api/libros`, que devuelve el catálogo completo. Si el catálogo crece, convendría paginarlo.
