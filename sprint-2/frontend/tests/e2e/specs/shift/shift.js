describe('Shift', () => {
  beforeEach(() => {
    cy.deleteAllButArs();
    cy.createDemoEntities();
    cy.demoMemberLogin();
  });

  afterEach(() => {
    cy.logout();
    cy.deleteAllButArs();
  });

  it('member creates shift successfully', () => {
    const ACTIVITY_NAME = 'Community Food Delivery';
    const REGION = 'Lisbon';
    const ACTIVITY_LIMIT = '3';
    const DESCRIPTION = 'Deliver food baskets to local families';

    const SHIFT_LOCATION = 'Main Community Distribution Warehouse';
    const SHIFT_LIMIT = '2';

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
    cy.get('body').then(($body) => {
      const alertCloseButtons = $body.find('[role="alert"] button');
      if (alertCloseButtons.length > 0) {
        cy.wrap(alertCloseButtons).click({ multiple: true, force: true });
      }
    });
    cy.get('[data-cy="newActivity"]').click({ force: true });
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(ACTIVITY_LIMIT);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(4)
      .click({ force: true });

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .first()
      .find('[data-cy="manageShifts"]')
      .click();

    cy.wait('@getShifts');

    cy.get('[data-cy="newShift"]').click();
    cy.get('[data-cy="locationInput"]').type(SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').type(SHIFT_LIMIT);

    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(2)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(3)
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').click({ force: true });
    cy.wait('@createShift').its('response.statusCode').should('eq', 200);

    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .should('have.length', 1)
      .first()
      .children()
      .should('have.length', 4);

    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .first()
      .children()
      .eq(0)
      .should('contain', SHIFT_LOCATION);

    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .first()
      .children()
      .eq(1)
      .should('contain', SHIFT_LIMIT);
  });

  it('save is disabled when location length is outside [20, 200]', () => {
    const ACTIVITY_NAME = 'Shift Validation Activity';
    const REGION = 'Lisbon';
    const ACTIVITY_LIMIT = '3';
    const DESCRIPTION = 'Validate location size constraints for shift';

    const SHORT_LOCATION = 'Short location name';
    const VALID_LOCATION = 'Main Community Distribution Warehouse';
    const LONG_LOCATION = 'L'.repeat(201);
    const SHIFT_LIMIT = '2';

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
    cy.get('body').then(($body) => {
      const alertCloseButtons = $body.find('[role="alert"] button');
      if (alertCloseButtons.length > 0) {
        cy.wrap(alertCloseButtons).click({ multiple: true, force: true });
      }
    });
    cy.get('[data-cy="newActivity"]').click({ force: true });
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(ACTIVITY_LIMIT);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(4)
      .click({ force: true });

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .first()
      .find('[data-cy="manageShifts"]')
      .click();

    cy.wait('@getShifts');

    cy.get('[data-cy="newShift"]').click();
    cy.get('[data-cy="participantsLimitInput"]').type(SHIFT_LIMIT);

    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(2)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(3)
      .click({ force: true });

    cy.get('body').type('{esc}');
    cy.get('body').click(0, 0, { force: true });

    cy.get('[data-cy="locationInput"]').type(SHORT_LOCATION);
    cy.get('[data-cy="saveShift"]').should('be.disabled');

    cy.get('[data-cy="locationInput"]').clear().type(VALID_LOCATION);
    cy.get('[data-cy="saveShift"]').should('not.be.disabled');

    cy.get('[data-cy="locationInput"]').clear().type(LONG_LOCATION, {
      delay: 0,
    });
    cy.get('[data-cy="saveShift"]').should('be.disabled');
  });

  it('shows an error when shift start time is after end time', () => {
    const ACTIVITY_NAME = 'Shift Date Order Validation';
    const REGION = 'Lisbon';
    const ACTIVITY_LIMIT = '3';
    const DESCRIPTION = 'Validate start-after-end shift date invariant';

    const SHIFT_LOCATION = 'Main Community Distribution Warehouse';
    const SHIFT_LIMIT = '2';

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
    cy.get('body').then(($body) => {
      const alertCloseButtons = $body.find('[role="alert"] button');
      if (alertCloseButtons.length > 0) {
        cy.wrap(alertCloseButtons).click({ multiple: true, force: true });
      }
    });
    cy.get('[data-cy="newActivity"]').click({ force: true });
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(ACTIVITY_LIMIT);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(4)
      .click({ force: true });

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .first()
      .find('[data-cy="manageShifts"]')
      .click();

    cy.wait('@getShifts');

    cy.get('[data-cy="newShift"]').click();
    cy.get('[data-cy="locationInput"]').type(SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').type(SHIFT_LIMIT);

    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(3)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(2)
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').click({ force: true });
    cy.wait('@createShift').its('response.statusCode').should('eq', 400);

    cy.get('[role="alert"]').should('exist');
    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .first()
      .children()
      .should('have.length', 1);
  });

  it('shows an error when shift dates are outside activity period', () => {
    const ACTIVITY_NAME = 'Shift Activity Period Validation';
    const REGION = 'Lisbon';
    const ACTIVITY_LIMIT = '3';
    const DESCRIPTION = 'Validate shift dates inside activity period invariant';

    const SHIFT_LOCATION = 'Main Community Distribution Warehouse';
    const SHIFT_LIMIT = '2';

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
    cy.get('body').then(($body) => {
      const alertCloseButtons = $body.find('[role="alert"] button');
      if (alertCloseButtons.length > 0) {
        cy.wrap(alertCloseButtons).click({ multiple: true, force: true });
      }
    });
    cy.get('[data-cy="newActivity"]').click({ force: true });
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(ACTIVITY_LIMIT);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(4)
      .click({ force: true });

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .first()
      .find('[data-cy="manageShifts"]')
      .click();

    cy.wait('@getShifts');

    cy.get('[data-cy="newShift"]').click();
    cy.get('[data-cy="locationInput"]').type(SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').type(SHIFT_LIMIT);

    // start < end, but both are outside activity period (before activity start)
    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').click({ force: true });
    cy.wait('@createShift').its('response.statusCode').should('eq', 400);

    cy.get('[role="alert"]').should('exist');
    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .first()
      .children()
      .should('have.length', 1);
  });

  it('hides new shift button when activity is not approved', () => {
    const JUSTIFICATION =
      'Temporarily suspended for schedule reorganization and review';

    cy.createDatabaseInfoForEnrollments();

    cy.intercept('PUT', '/activities/*/suspend/*').as('suspendActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/activities/*/shifts').as('getShifts');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');

    cy.contains('[data-cy="memberActivitiesTable"] tbody tr', 'A1')
      .find('[data-cy="suspendButton"]')
      .click();
    cy.get('[data-cy="suspensionReasonInput"]').type(JUSTIFICATION);
    cy.get('[data-cy="suspendActivity"]').click();
    cy.wait('@suspendActivity').its('response.statusCode').should('eq', 200);

    // refresh activities table to ensure latest state is shown
    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');

    cy.contains('[data-cy="memberActivitiesTable"] tbody tr', 'A1')
      .should('contain', 'SUSPENDED')
      .find('[data-cy="manageShifts"]')
      .click();
    cy.wait('@getShifts');

    cy.get('[data-cy="newShift"]').should('not.exist');
  });

  it('shows an error when total shifts capacity exceeds activity capacity', () => {
    const ACTIVITY_NAME = 'Shift Total Capacity Validation';
    const REGION = 'Lisbon';
    const ACTIVITY_LIMIT = '3';
    const DESCRIPTION = 'Validate total shifts capacity against activity limit';

    const FIRST_SHIFT_LOCATION = 'North Community Distribution Warehouse';
    const SECOND_SHIFT_LOCATION = 'South Community Distribution Warehouse';
    const SHIFT_LIMIT = '2';

    cy.intercept('POST', '/activities').as('createActivity');
    cy.intercept('GET', '/users/*/getInstitution').as('getInstitution');
    cy.intercept('GET', '/themes/availableThemes').as('availableThemes');

    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();
    cy.wait('@getInstitution');
    cy.get('[data-cy="newActivity"]').click();
    cy.wait('@availableThemes');

    cy.get('[data-cy="nameInput"]').type(ACTIVITY_NAME);
    cy.get('[data-cy="regionInput"]').type(REGION);
    cy.get('[data-cy="participantsNumberInput"]').type(ACTIVITY_LIMIT);
    cy.get('[data-cy="descriptionInput"]').type(DESCRIPTION);

    cy.get('#applicationDeadlineInput-input').click();
    cy.get('#applicationDeadlineInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(0)
      .click({ force: true });

    cy.get('#startingDateInput-input').click();
    cy.get('#startingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(1)
      .click({ force: true });

    cy.get('#endingDateInput-input').click();
    cy.get('#endingDateInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(5)
      .click({ force: true });

    cy.get('[data-cy="saveActivity"]').click();
    cy.wait('@createActivity');

    cy.intercept('GET', '/activities/*/shifts').as('getShifts');
    cy.intercept('POST', '/activities/*/shift').as('createShift');

    cy.get('[data-cy="memberActivitiesTable"] tbody tr')
      .first()
      .find('[data-cy="manageShifts"]')
      .click();

    cy.wait('@getShifts');

    // First shift: accepted (2 <= 3)
    cy.get('[data-cy="newShift"]').click();
    cy.get('[data-cy="locationInput"]').type(FIRST_SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').type(SHIFT_LIMIT);

    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(2)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(3)
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').click({ force: true });
    cy.wait('@createShift').its('response.statusCode').should('eq', 200);

    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .should('have.length', 1)
      .first()
      .should('contain', FIRST_SHIFT_LOCATION);

    // Second shift: rejected because total would be 4 > 3
    cy.get('[data-cy="newShift"]').click();
    cy.get('[data-cy="locationInput"]').type(SECOND_SHIFT_LOCATION);
    cy.get('[data-cy="participantsLimitInput"]').type(SHIFT_LIMIT);

    cy.get('#startTimeInput-input').click();
    cy.get('#startTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(3)
      .click({ force: true });

    cy.get('#endTimeInput-input').click();
    cy.get('#endTimeInput-wrapper.date-time-picker')
      .find('.datepicker-day-text')
      .eq(4)
      .click({ force: true });

    cy.get('[data-cy="saveShift"]').click({ force: true });
    cy.wait('@createShift').its('response.statusCode').should('eq', 400);

    cy.get('[role="alert"]').should('exist');
    cy.get('[data-cy="activityShiftsTable"] tbody tr')
      .should('have.length', 1)
      .first()
      .should('contain', FIRST_SHIFT_LOCATION)
      .and('not.contain', SECOND_SHIFT_LOCATION);
  });
});
