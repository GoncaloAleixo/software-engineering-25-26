package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@DataJpaTest
class CreateShiftMethodTest extends SpockTest {
    Activity activity = Mock()
    def shiftDto
    def activityState
    def activityStartingDate
    def activityEndingDate
    def activityParticipantsLimit

    def setup() {
        given: "shift info"
        shiftDto = new ShiftDto()
        shiftDto.name = SHIFT_NAME_1
        shiftDto.startingDate = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.endingDate = DateHandler.toISOString(IN_THREE_DAYS)
        shiftDto.participantsLimit = 2
        activityState = Activity.State.APPROVED
        activityStartingDate = IN_ONE_DAY
        activityEndingDate = IN_THREE_DAYS
        activityParticipantsLimit = 10
        activity.getState() >> { activityState }
        activity.getStartingDate() >> { activityStartingDate }
        activity.getEndingDate() >> { activityEndingDate }
        activity.getParticipantsNumberLimit() >> { activityParticipantsLimit }
    }

    def "create shift with valid activity"() {
        given:
        activity.getShifts() >> []

        when:
        def result = new Shift(activity, shiftDto)

        then: "check result"
        result.getActivity() == activity
        result.getName() == SHIFT_NAME_1
        result.getStartingDate() == IN_TWO_DAYS
        result.getEndingDate() == IN_THREE_DAYS
        result.getParticipantsLimit() == 2
        result.getEnrollments().isEmpty()
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift where start and end dates match activity period"() {
        given:
        activity.getShifts() >> []
        activityStartingDate = IN_TWO_DAYS
        activityEndingDate = IN_THREE_DAYS

        when:
        def result = new Shift(activity, shiftDto)

        then:
        result.getStartingDate() == IN_TWO_DAYS
        result.getEndingDate() == IN_THREE_DAYS
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with starting date before activity period"() {
        given:
        activity.getShifts() >> []
        activityStartingDate = IN_THREE_DAYS
        activityEndingDate = IN_THREE_DAYS.plusDays(1)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_DATES_OUTSIDE_ACTIVITY_PERIOD
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with ending date after activity period"() {
        given:
        activity.getShifts() >> []
        activityStartingDate = IN_ONE_DAY
        activityEndingDate = IN_TWO_DAYS

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_DATES_OUTSIDE_ACTIVITY_PERIOD
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with non approved activity state"() {
        given:
        activity.getShifts() >> []
        activityState = Activity.State.SUSPENDED

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_NOT_APPROVED
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift where total participants limit matches activity limit"() {
        given:
        def existingShift = Mock(Shift)
        existingShift.getParticipantsLimit() >> 1
        activity.getShifts() >> [existingShift]
        activityParticipantsLimit = 3
        shiftDto.participantsLimit = 2

        when:
        def result = new Shift(activity, shiftDto)

        then:
        result.getParticipantsLimit() == 2
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with total participants limit above activity limit"() {
        given:
        def existingShift = Mock(Shift)
        existingShift.getParticipantsLimit() >> 2
        activity.getShifts() >> [existingShift]
        activityParticipantsLimit = 3
        shiftDto.participantsLimit = 2

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_PARTICIPANTS_LIMIT_EXCEEDED
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with participants limit equal to zero"() {
        given:
        activity.getShifts() >> []
        shiftDto.participantsLimit = 0

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_INVALID
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with participants limit equal to one"() {
        given:
        activity.getShifts() >> []
        shiftDto.participantsLimit = 1

        when:
        def result = new Shift(activity, shiftDto)

        then:
        result.getParticipantsLimit() == 1
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with participants limit less than zero"() {
        given:
        activity.getShifts() >> []
        shiftDto.participantsLimit = -1

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_INVALID
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with null participants limit"() {
        given:
        activity.getShifts() >> []
        shiftDto.participantsLimit = null

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_INVALID
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with null name"() {
        given:
        activity.getShifts() >> []
        shiftDto.name = null

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NAME_INVALID
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with name too short"() {
        given:
        activity.getShifts() >> []
        shiftDto.name = SHIFT_NAME_TOO_SHORT

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NAME_INVALID
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with name too long"() {
        given:
        activity.getShifts() >> []
        shiftDto.name = SHIFT_NAME_TOO_LONG

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_NAME_INVALID
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with starting date after ending date"() {
        given:
        activity.getShifts() >> []
        shiftDto.startingDate = DateHandler.toISOString(IN_THREE_DAYS)
        shiftDto.endingDate = DateHandler.toISOString(IN_TWO_DAYS)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_START_AFTER_END
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with starting date equal to ending date"() {
        given:
        activity.getShifts() >> []
        shiftDto.startingDate = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.endingDate = DateHandler.toISOString(IN_TWO_DAYS)

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_START_AFTER_END
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with null starting date"() {
        given:
        activity.getShifts() >> []
        shiftDto.startingDate = null

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_START_AFTER_END
        and: "invocations"
        1 * activity.addShift(_)
    }

    def "create shift with null ending date"() {
        given:
        activity.getShifts() >> []
        shiftDto.endingDate = null

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_START_AFTER_END
        and: "invocations"
        1 * activity.addShift(_)
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
