// Comandos de apoyo para los flujos de BiblioTech.

/** API del backend (los datos de preparación se crean directamente por la API). */
const API = 'http://localhost:8080/api';

/** Crea un libro por la API y devuelve el cuerpo de la respuesta. */
Cypress.Commands.add('crearLibro', (ejemplares) => {
  const isbn = `CY-${Date.now()}-${Cypress._.random(1000, 9999)}`;
  return cy
    .request('POST', `${API}/libros`, {
      isbn,
      titulo: `Libro ${isbn}`,
      autor: 'Autor Cypress',
      ejemplaresDisponibles: ejemplares,
    })
    .its('body');
});

/** Crea un estudiante ACTIVO por la API y devuelve el cuerpo de la respuesta. */
Cypress.Commands.add('crearEstudiante', () => {
  const dni = `${Date.now()}${Cypress._.random(10, 99)}`.slice(-8);
  return cy
    .request('POST', `${API}/estudiantes`, { dni, nombre: `Estudiante ${dni}` })
    .its('body');
});

/** Selecciona en un <select> la opción cuyo texto contiene el valor indicado. */
Cypress.Commands.add('seleccionarQueContenga', (selector, texto) => {
  cy.get(`${selector} option`)
    .contains(texto)
    .then((opcion) => cy.get(selector).select(opcion.text()));
});
