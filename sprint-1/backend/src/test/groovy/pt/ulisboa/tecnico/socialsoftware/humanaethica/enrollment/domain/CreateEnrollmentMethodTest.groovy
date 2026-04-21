package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateEnrollmentMethodTest extends SpockTest {
    Activity activity = Mock()
    Activity otherActivity = Mock()
    Volunteer volunteer = Mock()
    Volunteer otherVolunteer = Mock()
    Enrollment otherEnrollment = Mock()
    Shift shiftOne = Mock()
    Shift shiftTwo = Mock()
    def enrollmentDto

    def setup() {
        enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
    }

    def "create enrollment"() {
        given:
        volunteer.getEnrollments() >> [otherEnrollment]
        otherEnrollment.getActivity() >> otherActivity
        shiftOne.getActivity() >> activity
        activity.getApplicationDeadline() >> IN_ONE_DAY

        when:
        def result = new Enrollment(volunteer, [shiftOne], enrollmentDto)

        then:
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.enrollmentDateTime.isBefore(LocalDateTime.now())
        result.activity == activity
        result.volunteer == volunteer
        result.shifts.size() == 1
        1 * volunteer.addEnrollment(_)
        1 * shiftOne.addEnrollment(_)
    }

    def "create enrollment with associated shifts"() {
        given:
        volunteer.getEnrollments() >> [otherEnrollment]
        otherEnrollment.getActivity() >> otherActivity
        shiftOne.getActivity() >> activity
        shiftTwo.getActivity() >> activity
        shiftOne.getStartingDate() >> IN_TWO_DAYS
        shiftOne.getEndingDate() >> IN_TWO_DAYS.plusHours(2)
        shiftTwo.getStartingDate() >> IN_TWO_DAYS.plusHours(2)
        shiftTwo.getEndingDate() >> IN_TWO_DAYS.plusHours(4)
        activity.getApplicationDeadline() >> IN_ONE_DAY

        when:
        def result = new Enrollment(volunteer, [shiftOne, shiftTwo], enrollmentDto)

        then:
        result.shifts.size() == 2
        1 * volunteer.addEnrollment(_)
        1 * shiftOne.addEnrollment(_)
        1 * shiftTwo.addEnrollment(_)
    }

    def "create enrollment and violate shifts must belong to enrollment activity invariant"() {
        given:
        volunteer.getEnrollments() >> []
        shiftOne.getActivity() >> activity
        shiftTwo.getActivity() >> otherActivity
        activity.getApplicationDeadline() >> IN_ONE_DAY

        when:
        new Enrollment(volunteer, [shiftOne, shiftTwo], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_NOT_IN_ACTIVITY
    }

    def "create enrollment and violate shifts overlap invariant"() {
        given:
        volunteer.getEnrollments() >> []
        shiftOne.getActivity() >> activity
        shiftTwo.getActivity() >> activity
        shiftOne.getStartingDate() >> IN_TWO_DAYS
        shiftOne.getEndingDate() >> IN_TWO_DAYS.plusHours(3)
        shiftTwo.getStartingDate() >> IN_TWO_DAYS.plusHours(2)
        shiftTwo.getEndingDate() >> IN_TWO_DAYS.plusHours(5)
        activity.getApplicationDeadline() >> IN_ONE_DAY

        when:
        new Enrollment(volunteer, [shiftOne, shiftTwo], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_OVERLAP
    }

    @Unroll
    def "create enrollment and violate motivation is required invariant: motivation=#motivation"() {
        given:
        volunteer.getEnrollments() >> []
        shiftOne.getActivity() >> activity
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrollmentDto.motivation = motivation

        when:
        new Enrollment(volunteer, [shiftOne], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        motivation || errorMessage
        null       || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "   "      || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "< 10"     || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
    }

    def "create enrollment and violate enrollment before deadline invariant"() {
        given:
        volunteer.getEnrollments() >> []
        shiftOne.getActivity() >> activity
        activity.getApplicationDeadline() >> ONE_DAY_AGO
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(volunteer, [shiftOne], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_AFTER_DEADLINE
    }

    def "create enrollment and violate enroll once invariant"() {
        given:
        volunteer.getEnrollments() >> [otherEnrollment]
        otherEnrollment.getActivity() >> activity
        shiftOne.getActivity() >> activity
        activity.getApplicationDeadline() >> IN_ONE_DAY
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1

        when:
        new Enrollment(volunteer, [shiftOne], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
