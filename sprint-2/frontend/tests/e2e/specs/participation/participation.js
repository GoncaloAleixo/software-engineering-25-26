describe('Participation', () => {
  const MEMBER_REVIEW_1 = 'The volunteer did an okay job';
  const MEMBER_REVIEW_2 = 'The volunteer did a good job';
  const VOLUNTEER_REVIEW = 'The activity was well organized';
  const SHIFT_LOCATION = 'Lisbon Secondary Shift 333';
  const DB_CREDENTIALS = {
    user: Cypress.env('psql_db_username'),
    host: Cypress.env('psql_db_host'),
    database: Cypress.env('psql_db_name'),
    password: Cypress.env('psql_db_password'),
    port: Cypress.env('psql_db_port'),
  };

  beforeEach(() => {
    cy.deleteAllButArs();
    cy.createDemoEntities();
    cy.createDatabaseInfoForParticipations();
  });

  afterEach(() => {
    cy.deleteAllButArs();
  });

  const openMemberActivityA1Enrollments = () => {
    cy.demoMemberLogin();
    cy.get('[data-cy="institution"]').click();
    cy.get('[data-cy="activities"]').click();

    cy.contains('[data-cy="memberActivitiesTable"] tbody tr', 'A1').as(
      'activityA1Row',
    );

    cy.get('@activityA1Row').children().eq(3).should('contain', 2);
    cy.get('@activityA1Row').find('[data-cy="showEnrollments"]').click();
    cy.get('[data-cy="activityEnrollmentsTable"]').should('be.visible');
  };

  const getDemoVolunteerEnrollmentRow = () =>
    cy
      .contains(
        '[data-cy="activityEnrollmentsTable"] tbody tr td',
        /^DEMO-VOLUNTEER$/,
      )
      .parent('tr');

  const createParticipationForVolunteer = (rating, review) => {
    getDemoVolunteerEnrollmentRow().as('targetEnrollmentRow');

    cy.get('@targetEnrollmentRow').children().eq(4).should('contain', 'false');
    cy.get('@targetEnrollmentRow')
      .find('[data-cy="selectParticipantButton"]')
      .click();

    cy.get('[data-cy="participationShiftSelect"]').click();
    cy.contains('.v-list-item__title', SHIFT_LOCATION).click();
    cy.get('body').type('{esc}');

    if (rating !== null) {
      cy.get('[data-cy="participantsNumberInput"]').clear().type(`${rating}`);
    }

    if (review !== null) {
      cy.get('[data-cy="participantsReviewInput"]').clear().type(review);
    }

    cy.get('[data-cy="createParticipation"]').click();
  };

  it('create participation selecting one enrollment shift', () => {
    cy.intercept('POST', '/participations/*/enrollment/*').as(
      'createParticipation',
    );

    openMemberActivityA1Enrollments();
    createParticipationForVolunteer(3, MEMBER_REVIEW_1);

    cy.wait('@createParticipation').then(({ request, response }) => {
      expect(response.statusCode).to.equal(200);
      expect(request.url).to.include('/participations/3/enrollment/1');
    });

    getDemoVolunteerEnrollmentRow().children().eq(4).should('contain', 'true');

    cy.get('[data-cy="getActivities"]').click();
    cy.contains('[data-cy="memberActivitiesTable"] tbody tr', 'A1')
      .children()
      .eq(4)
      .should('contain', 2);

    cy.logout();
  });

  it('update participation', () => {
    openMemberActivityA1Enrollments();

    createParticipationForVolunteer(3, MEMBER_REVIEW_1);

    getDemoVolunteerEnrollmentRow()
      .children()
      .eq(2)
      .invoke('text')
      .should('include', MEMBER_REVIEW_1)
      .and('include', '3/5');

    getDemoVolunteerEnrollmentRow().find('[data-cy="editParticipantButton"]').click();

    cy.get('[data-cy="participantsNumberInput"]').clear().type('5');
    cy.get('[data-cy="participantsReviewInput"]').clear().type(MEMBER_REVIEW_2);
    cy.get('[data-cy="createParticipation"]').click();

    getDemoVolunteerEnrollmentRow()
      .children()
      .eq(2)
      .invoke('text')
      .should('include', MEMBER_REVIEW_2)
      .and('include', '5/5');

    cy.logout();

    cy.demoVolunteerLogin();
    cy.get('[data-cy="volunteerEnrollments"]').click();
    cy.contains('[data-cy="volunteerEnrollmentsTable"] tbody tr', 'A1').as(
      'volunteerA1Row',
    );

    cy.get('@volunteerA1Row').find('[data-cy="writeParticipationButton"]').click();
    cy.get('[data-cy="ratingInput"]').clear().type('3');
    cy.get('[data-cy="reviewInput"]').clear().type(VOLUNTEER_REVIEW);
    cy.get('[data-cy="saveParticipation"]').click();

    cy.contains('[data-cy="volunteerEnrollmentsTable"] tbody tr', 'A1')
      .children()
      .eq(6)
      .invoke('text')
      .should('include', MEMBER_REVIEW_2)
      .and('include', '5/5');

    cy.contains('[data-cy="volunteerEnrollmentsTable"] tbody tr', 'A1')
      .children()
      .eq(7)
      .invoke('text')
      .should('include', VOLUNTEER_REVIEW)
      .and('include', '3/5');

    cy.logout();

    openMemberActivityA1Enrollments();

    getDemoVolunteerEnrollmentRow()
      .children()
      .eq(2)
      .invoke('text')
      .should('include', MEMBER_REVIEW_2)
      .and('include', '5/5');

    getDemoVolunteerEnrollmentRow()
      .children()
      .eq(3)
      .invoke('text')
      .should('include', VOLUNTEER_REVIEW)
      .and('include', '3/5');

    cy.logout();
  });

  it('delete participation', () => {
    openMemberActivityA1Enrollments();

    createParticipationForVolunteer(3, MEMBER_REVIEW_1);

    getDemoVolunteerEnrollmentRow().children().eq(4).should('contain', 'true');

    getDemoVolunteerEnrollmentRow()
      .find('[data-cy="deleteParticipantButton"]')
      .click();

    cy.get('[data-cy="deleteParticipationDialogButton"]').click();

    getDemoVolunteerEnrollmentRow().children().eq(4).should('contain', 'false');

    cy.get('[data-cy="getActivities"]').click();
    cy.contains('[data-cy="memberActivitiesTable"] tbody tr', 'A1')
      .children()
      .eq(4)
      .should('contain', 1);

    cy.logout();
  });

  it('hides select participant action when all enrollment shifts are full', () => {
    cy.task('queryDatabase', {
      query: 'UPDATE shift SET participants_limit = 1 WHERE id = 1',
      credentials: DB_CREDENTIALS,
    });
    cy.task('queryDatabase', {
      query: 'DELETE FROM enrollment_shifts WHERE enrollments_id = 1 AND shifts_id = 3',
      credentials: DB_CREDENTIALS,
    });

    openMemberActivityA1Enrollments();

    getDemoVolunteerEnrollmentRow().children().eq(4).should('contain', 'false');
    getDemoVolunteerEnrollmentRow()
      .find('[data-cy="selectParticipantButton"]')
      .should('not.exist');

    cy.logout();
  });
});
