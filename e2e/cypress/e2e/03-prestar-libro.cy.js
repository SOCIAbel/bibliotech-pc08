// Flujo 3: prestar un libro y ver bajar sus ejemplares (Pantalla 2, RN-03 y RN-04)
describe('Flujo 3 · Prestar un libro y ver bajar sus ejemplares', () => {
  it('al prestar baja un ejemplar y al devolver se restituye', () => {
    cy.crearLibro(3).then((libro) => {
      cy.crearEstudiante().then((estudiante) => {
        cy.visit('/prestamos');
        cy.seleccionarQueContenga('[data-cy=select-estudiante]', estudiante.dni);
        cy.seleccionarQueContenga('[data-cy=select-libro]', libro.isbn);
        cy.get('[data-cy=btn-registrar-prestamo]').click();

        cy.get('[data-cy=mensaje-prestamo]')
          .should('have.class', 'correcto')
          .and('contain', 'Quedan 2 ejemplares');
        cy.get('[data-cy=select-libro]').should('contain', `${libro.isbn} - ${libro.titulo} (2 ej.)`);
        cy.screenshot('flujo3-prestamo-registrado', { capture: 'viewport' });

        // El catálogo refleja el ejemplar prestado
        cy.get('[data-cy=nav-libros]').click();
        cy.get(`[data-isbn="${libro.isbn}"] [data-cy=ejemplares-libro]`).should('have.text', '2');
        cy.get(`[data-isbn="${libro.isbn}"]`).scrollIntoView();
        cy.screenshot('flujo3-catalogo-ejemplar-menos', { capture: 'viewport' });

        // Devolver (RN-04) restituye el ejemplar
        cy.get('[data-cy=nav-prestamos]').click();
        cy.contains('[data-cy=tabla-prestamos] tr', libro.titulo).find('[data-cy=btn-devolver]').click();
        cy.get('[data-cy=mensaje-prestamo]').should('contain', 'devuelto');
        cy.contains('[data-cy=tabla-prestamos] tr', libro.titulo)
          .find('[data-cy=estado-prestamo]')
          .invoke('text')
          .should((texto) => expect(texto.trim()).to.eq('DEVUELTO')); // la celda también aloja la marca VENCIDO (RN-05)
        cy.get('[data-cy=select-libro]').should('contain', `${libro.isbn} - ${libro.titulo} (3 ej.)`);
      });
    });
  });

  it('muestra el mensaje de RN-03 si el libro no tiene ejemplares', () => {
    cy.crearLibro(0).then((libro) => {
      cy.crearEstudiante().then((estudiante) => {
        cy.visit('/prestamos');
        cy.seleccionarQueContenga('[data-cy=select-estudiante]', estudiante.dni);
        cy.seleccionarQueContenga('[data-cy=select-libro]', libro.isbn);
        cy.get('[data-cy=btn-registrar-prestamo]').click();
        cy.get('[data-cy=mensaje-prestamo]')
          .should('have.class', 'error')
          .and('contain', 'El libro no tiene ejemplares disponibles');
        cy.screenshot('flujo3-rechazo-sin-ejemplares', { capture: 'viewport' });
      });
    });
  });
});
