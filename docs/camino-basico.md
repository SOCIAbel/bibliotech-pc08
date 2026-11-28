# Método del camino básico

Código analizado: `backend/src/main/java/upeu/bibliotech_v2/service/PrestamoService.java`.
Pruebas: `backend/src/test/java/upeu/bibliotech_v2/unitarias/RegistrarPrestamoCaminoBasicoTest.java` y `DevolverLibroCaminoBasicoTest.java`.

## 1. registrarPrestamo() — RN-03

```java
Libro libro = libroRepository.buscarParaActualizar(libroId).orElse(null);                    // 1
if (libro == null)                                         // D1                    // 1
    throw new RecursoNoEncontradoException("El libro no existe");                   // 2
if (libro.getEjemplaresDisponibles() <= 0)                 // D2                    // 3
    throw new ReglaNegocioException("El libro no tiene ejemplares disponibles");    // 4
Estudiante estudiante = estudianteRepository.findById(estudianteId)
        .filter(Estudiante::esActivo).orElse(null);
if (estudiante == null)                                    // D3                    // 5
    throw new ReglaNegocioException("El estudiante no existe o no está ACTIVO");    // 6
long activos = prestamoRepository.countByEstudianteIdAndEstado(estudianteId, ACTIVO);
if (activos >= 3)                                          // D4                    // 7
    throw new ReglaNegocioException("El estudiante ya tiene 3 préstamos activos");  // 8
libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() - 1);               // 9
libroRepository.save(libro);
return prestamoRepository.save(new Prestamo(..., ACTIVO));                          // 9 -> 10 (fin)
```

![Grafo registrarPrestamo](grafos/grafo-registrarPrestamo.svg)

**Complejidad ciclomática**

| Fórmula | Cálculo | V(G) |
|---|---|---|
| Aristas − Nodos + 2 | 13 − 10 + 2 | **5** |
| Nodos predicado + 1 | 4 (D1–D4) + 1 | **5** |
| Regiones del grafo | 4 internas + 1 externa | **5** |

**Caminos independientes y casos de prueba**

| Camino | Recorrido | Datos de entrada | Resultado esperado | Prueba JUnit |
|---|---|---|---|---|
| C1 | 1 → 2 → 10 | libro inexistente | 404 “El libro no existe” | `c1_libroNoExiste` |
| C2 | 1 → 3 → 4 → 10 | libro con 0 ejemplares | 409 “sin ejemplares” | `c2_sinEjemplares` |
| C3 | 1 → 3 → 5 → 6 → 10 | estudiante INACTIVO | 409 “no está ACTIVO” | `c3_estudianteInactivo` |
| C4 | 1 → 3 → 5 → 7 → 8 → 10 | estudiante con 3 préstamos activos | 409 “ya tiene 3 préstamos” | `c4_tresPrestamosActivos` |
| C5 | 1 → 3 → 5 → 7 → 9 → 10 | libro con 2 ejemplares, estudiante ACTIVO con 2 préstamos | préstamo ACTIVO, quedan 1 ejemplar | `c5_prestamoExitoso` |

## 2. devolverLibro() — RN-04

Decisiones derivadas de la regla “el préstamo debe existir y estar ACTIVO”:

- **D1**: ¿el préstamo existe?
- **D2**: ¿el préstamo está ACTIVO?

```java
Prestamo prestamo = prestamoRepository.buscarParaActualizar(prestamoId).orElse(null);   // 1
if (prestamo == null)                                   // D1               // 1
    throw new RecursoNoEncontradoException("El préstamo no existe");        // 2
if (!ACTIVO.equals(prestamo.getEstado()))               // D2               // 3
    throw new ReglaNegocioException("El préstamo ya fue devuelto");         // 4
libro.setEjemplaresDisponibles(libro.getEjemplaresDisponibles() + 1);       // 5
prestamo.setEstado(DEVUELTO);  save(...)                                    // 5 -> 6 (fin)
```

![Grafo devolverLibro](grafos/grafo-devolverLibro.svg)

| Fórmula | Cálculo | V(G) |
|---|---|---|
| Aristas − Nodos + 2 | 7 − 6 + 2 | **3** |
| Nodos predicado + 1 | 2 + 1 | **3** |

| Camino | Recorrido | Datos de entrada | Resultado esperado | Prueba JUnit |
|---|---|---|---|---|
| C1 | 1 → 2 → 6 | préstamo 99 inexistente | 404 “El préstamo no existe” | `c1_prestamoNoExiste` |
| C2 | 1 → 3 → 4 → 6 | préstamo DEVUELTO | 409 “ya fue devuelto” | `c2_prestamoYaDevuelto` |
| C3 | 1 → 3 → 5 → 6 | préstamo ACTIVO, libro con 0 ejemplares | DEVUELTO, libro con 1 ejemplar y DISPONIBLE | `c3_devolucionExitosa` |
