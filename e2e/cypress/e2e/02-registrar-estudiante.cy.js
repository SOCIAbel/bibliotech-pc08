// Flujo 2: registrar un estudiante (Pantalla 2, RN-02)
describe('Flujo 2 · Registrar un estudiante', () => {
  beforeEach(() => cy.visit('/prestamos'));

  it('registra un estudiante que queda ACTIVO y disponible para préstamos', () => {
    const dni = `${Date.now()}`.slice(-8);
    cy.get('[data-cy=dni]').type(dni);
    cy.get('[data-cy=nombre]').type('Lucia Ramos');
    cy.get('[data-cy=btn-registrar-estudiante]').click();

    cy.get('[data-cy=mensaje-estudiante]')
      .should('have.class', 'correcto')
      .and('contain', 'Lucia Ramos registrado (ACTIVO)');
    cy.get('[data-cy=select-estudiante]').should('contain', `${dni} - Lucia Ramos (ACTIVO)`);
    cy.screenshot('flujo2-estudiante-registrado', { capture: 'viewport' });
  });

  it('rechaza un DNI repetido', () => {
    cy.crearEstudiante().then((estudiante) => {
      cy.get('[data-cy=dni]').type(estudiante.dni);
      cy.get('[data-cy=nombre]').type('Repetido');
      cy.get('[data-cy=btn-registrar-estudiante]').click();
      cy.get('[data-cy=mensaje-estudiante]')
        .should('have.class', 'error')
        .and('contain', 'Ya existe un estudiante con el DNI');
    });
  });
});
