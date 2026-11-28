// Flujo 1: registrar un libro y verlo en la lista (Pantalla 1, RN-01)
describe('Flujo 1 · Registrar un libro y verlo en el catálogo', () => {
  beforeEach(() => cy.visit('/libros'));

  it('registra un libro válido y aparece en la lista como DISPONIBLE', () => {
    const isbn = `978-${Date.now()}`;
    cy.get('[data-cy=isbn]').type(isbn);
    cy.get('[data-cy=titulo]').type('Pruebas de Software con Cypress');
    cy.get('[data-cy=autor]').type('Equipo QA BiblioTech');
    cy.get('[data-cy=ejemplares]').clear().type('4');
    cy.get('[data-cy=btn-registrar-libro]').click();

    cy.get('[data-cy=mensaje-libro]').should('contain', 'registrado').and('contain', 'DISPONIBLE');
    cy.get(`[data-isbn="${isbn}"]`)
      .should('contain', 'Pruebas de Software con Cypress')
      .and('contain', 'DISPONIBLE')
      .find('[data-cy=ejemplares-libro]')
      .should('have.text', '4');
    cy.screenshot('flujo1-libro-registrado', { capture: 'viewport' });
  });

  it('muestra los errores de validación si falta el ISBN o los ejemplares son negativos', () => {
    cy.get('[data-cy=titulo]').type('Sin ISBN');
    cy.get('[data-cy=autor]').type('Autor');
    cy.get('[data-cy=ejemplares]').clear().type('-2');
    cy.get('[data-cy=btn-registrar-libro]').click();

    cy.get('[data-cy=error-isbn]').should('be.visible');
    cy.get('[data-cy=error-ejemplares]').should('be.visible');
    cy.get('[data-cy=mensaje-libro]').should('not.exist');
    cy.screenshot('flujo1-validaciones', { capture: 'viewport' });
  });

  it('muestra el error del backend si el ISBN ya existe', () => {
    cy.crearLibro(1).then((libro) => {
      cy.get('[data-cy=isbn]').type(libro.isbn);
      cy.get('[data-cy=titulo]').type('Duplicado');
      cy.get('[data-cy=autor]').type('Autor');
      cy.get('[data-cy=btn-registrar-libro]').click();
      cy.get('[data-cy=error-libro]').should('contain', 'Ya existe un libro con el ISBN');
    });
  });
});
