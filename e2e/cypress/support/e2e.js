// Comandos de apoyo para los flujos de BiblioTech.

/** API del backend (los datos de preparación se crean directamente por la API). */
const API = 'http://localhost:8080/api';

/**
 * A01: los flujos se ejecutan como personal BIBLIOTECARIO, con la cuenta de prueba del perfil e2e
 * del backend (H2 en memoria, application-e2e.properties). No es una clave de ningún despliegue.
 */
const USUARIO = 'bibliotecario';
const CLAVE = 'clave-e2e-bibliotecario';
const AUTH = { user: USUARIO, pass: CLAVE };

/** Cada visita abre la aplicación con la sesión del bibliotecario ya iniciada (sessionStorage). */
Cypress.Commands.overwrite('visit', (visitar, url, opciones = {}) =>
  visitar(url, {
    ...opciones,
    onBeforeLoad(win) {
      const sesion = { usuario: USUARIO, roles: ['BIBLIOTECARIO'], token: btoa(`${USUARIO}:${CLAVE}`) };
      win.sessionStorage.setItem('bibliotech.sesion', JSON.stringify(sesion));
      if (opciones.onBeforeLoad) {
        opciones.onBeforeLoad(win);
      }
    },
  }),
);

/** Crea un libro por la API y devuelve el cuerpo de la respuesta. */
Cypress.Commands.add('crearLibro', (ejemplares) => {
  // ISBN de 17 caracteres: la columna admite 20 (letras, dígitos y guiones)
  const isbn = `CY${Date.now()}${Cypress._.random(10, 99)}`;
  return cy
    .request({
      method: 'POST',
      url: `${API}/libros`,
      auth: AUTH,
      body: { isbn, titulo: `Libro ${isbn}`, autor: 'Autor Cypress', ejemplaresDisponibles: ejemplares },
    })
    .its('body');
});

/** Crea un estudiante ACTIVO por la API y devuelve el cuerpo de la respuesta. */
Cypress.Commands.add('crearEstudiante', () => {
  const dni = `${Date.now()}${Cypress._.random(10, 99)}`.slice(-8);
  return cy
    .request({ method: 'POST', url: `${API}/estudiantes`, auth: AUTH, body: { dni, nombre: `Estudiante ${dni}` } })
    .its('body');
});

/** Selecciona en un <select> la opción cuyo texto contiene el valor indicado. */
Cypress.Commands.add('seleccionarQueContenga', (selector, texto) => {
  cy.get(`${selector} option`)
    .contains(texto)
    .then((opcion) => cy.get(selector).select(opcion.text()));
});
