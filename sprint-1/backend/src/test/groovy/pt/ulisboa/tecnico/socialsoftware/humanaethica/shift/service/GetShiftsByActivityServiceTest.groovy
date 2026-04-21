package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift

@DataJpaTest
class GetShiftsByActivityServiceTest extends SpockTest {
    def activity
    def otherActivity
    def firstShiftDto
    def secondShiftDto

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)

        firstShiftDto = createShiftDto(SHIFT_NAME_1, IN_TWO_DAYS, IN_TWO_DAYS.plusHours(10), 2)
        secondShiftDto = createShiftDto(SHIFT_NAME_2, IN_TWO_DAYS.plusHours(12), IN_THREE_DAYS.minusHours(1), 3)
    }

    def "get two shifts of the same activity"() {
        given:
        createShift(activity, firstShiftDto)
        createShift(activity, secondShiftDto)

        when:
        def shifts = shiftService.getShiftsByActivity(activity.id)

        then:
        shifts.size() == 2
        shifts.get(0).name == SHIFT_NAME_1
        shifts.get(1).name == SHIFT_NAME_2
        shifts.get(0).participantsLimit == 2
        shifts.get(1).participantsLimit == 3
        shifts.every { it.activityId == activity.id }
    }

    def "get one shift of an activity"() {
        given:
        createShift(activity, firstShiftDto)
        createShift(otherActivity, secondShiftDto)

        when:
        def shifts = shiftService.getShiftsByActivity(activity.id)

        then:
        shifts.size() == 1
        shifts.get(0).name == SHIFT_NAME_1
        shifts.get(0).activityId == activity.id
    }

    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        shiftService.getShiftsByActivity(activityId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        activityId || errorMessage
        null       || ErrorMessage.ACTIVITY_NOT_FOUND
        222        || ErrorMessage.ACTIVITY_NOT_FOUND
    }

    def createShift(activity, shiftDto) {
        def shift = new Shift(activity, shiftDto)
        shiftRepository.save(shift)
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
