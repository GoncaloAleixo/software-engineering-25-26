package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateParticipationServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    public static final String OTHER_ACTIVITY = 'otherActivity'
    def volunteer
    def enrollment
    def member
    def activity
    def shift
    def otherActivity
    def otherShift



    def setup() {
        def institution = institutionService.getDemoInstitution()
        volunteer = authUserService.loginDemoVolunteerAuth().getUser()
        member = authUserService.loginDemoMemberAuth().getUser()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,3,ACTIVITY_DESCRIPTION_1,
                TWO_DAYS_AGO, ONE_DAY_AGO, NOW,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)
        shift = createParticipationShift(activity)
        enrollment = createParticipationEnrollment(volunteer, shift)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)
        otherShift = createParticipationShift(otherActivity)
    }

    def 'create participation as member' () {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.enrollmentId = enrollment.id
        participationDto.shiftId = shift.id

        when:
        def result = participationService.createParticipation(activity.id, participationDto)

        then:
        result.memberRating == 5
        result.memberReview == MEMBER_REVIEW
        result.shiftId == shift.id
        and:
        participationRepository.findAll().size() == 1
        def storedParticipation = participationRepository.findAll().get(0)
        storedParticipation.memberRating == 5
        storedParticipation.memberReview == MEMBER_REVIEW
        storedParticipation.acceptanceDate.isBefore(LocalDateTime.now())
        storedParticipation.activity.id == activity.id
        storedParticipation.shift.id == shift.id
        storedParticipation.volunteer.id == volunteer.id
        storedParticipation.enrollment.id == enrollment.id
    }

    def 'create participation as member with final api arguments' () {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.enrollmentId = enrollment.id
        participationDto.shiftId = shift.id

        when:
        def result = participationService.createParticipation(shift.id, enrollment.id, participationDto)

        then:
        result.memberRating == 5
        result.memberReview == MEMBER_REVIEW
        result.shiftId == shift.id
        participationRepository.findAll().size() == 1
    }

    def 'create participation when shift is full'() {
        given:
        shift.setParticipantsLimit(1)
        shiftRepository.save(shift)

        def volunteerTwo = createVolunteer(USER_2_NAME, USER_2_USERNAME + "_t117", "user2_t117@mail.com", AuthUser.Type.NORMAL, User.State.APPROVED)
        def enrollmentTwo = createParticipationEnrollment(volunteerTwo, shift)
        def firstParticipationDto = new ParticipationDto()
        firstParticipationDto.enrollmentId = enrollmentTwo.id
        firstParticipationDto.shiftId = shift.id
        firstParticipationDto.memberReview = MEMBER_REVIEW
        firstParticipationDto.memberRating = 3
        participationService.createParticipation(activity.id, firstParticipationDto)

        def secondParticipationDto = new ParticipationDto()
        secondParticipationDto.enrollmentId = enrollment.id
        secondParticipationDto.shiftId = shift.id
        secondParticipationDto.memberReview = MEMBER_REVIEW
        secondParticipationDto.memberRating = 3

        when:
        participationService.createParticipation(activity.id, secondParticipationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_IS_FULL
        participationRepository.findAll().size() == 1
    }

    def 'create participation with shift not in enrollment'() {
        given:
        shift.setParticipantsLimit(2)
        shiftRepository.save(shift)
        def otherShiftDto = createShiftDto(SHIFT_NAME_2, ONE_DAY_AGO.plusHours(1), NOW.minusHours(1), 1)
        def sameActivityShift = new Shift(activity, otherShiftDto)
        shiftRepository.save(sameActivityShift)

        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.enrollmentId = enrollment.id
        participationDto.shiftId = sameActivityShift.id

        when:
        participationService.createParticipation(activity.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_SHIFT_NOT_IN_ENROLLMENT
        participationRepository.findAll().size() == 0
    }


    @Unroll
    def 'invalid arguments: enrollmentId=#enrollmentId | activityId=#activityId | shiftId=#shiftId'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.enrollmentId = getEnrollmentId(enrollmentId)
        participationDto.shiftId = getShiftId(shiftId)

        when:
        participationService.createParticipation(getActivityId(activityId), getParticipationDto(participationValue,participationDto))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        enrollmentId | activityId | shiftId         | participationValue || errorMessage
        null         | EXIST      | EXIST           | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        NO_EXIST     | EXIST      | EXIST           | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        OTHER_ACTIVITY | EXIST    | EXIST           | EXIST              || ErrorMessage.ENROLLMENT_NOT_FOUND
        EXIST        | null       | EXIST           | EXIST              || ErrorMessage.ACTIVITY_NOT_FOUND
        EXIST        | NO_EXIST   | EXIST           | EXIST              || ErrorMessage.ACTIVITY_NOT_FOUND
        EXIST        | EXIST      | null            | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST        | EXIST      | NO_EXIST        | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST        | EXIST      | OTHER_ACTIVITY  | EXIST              || ErrorMessage.SHIFT_NOT_FOUND
        EXIST        | EXIST      | EXIST           | null               || ErrorMessage.PARTICIPATION_REQUIRES_INFORMATION
    }

    @Unroll
    def 'invalid arguments: rating=#rating | review=#review'() {
        given:
        def participationDto = new ParticipationDto()
        participationDto.volunteerReview = review
        participationDto.volunteerRating = rating
        participationDto.enrollmentId = enrollment.id
        participationDto.shiftId = shift.id

        when:
        participationService.createParticipation(activity.id, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        participationRepository.findAll().size() == 0

        where:
        review                              | rating || errorMessage
        "A".repeat(MAX_REVIEW_LENGTH + 1)   | 5      || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        ""                                  | 5      || ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID
        VOLUNTEER_REVIEW                    | -1     || ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
        VOLUNTEER_REVIEW                    | 10     || ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE
    }

    def getEnrollmentId(enrollmentId) {
        if (enrollmentId == EXIST)
            return enrollment.id
        else if (enrollmentId == NO_EXIST)
            return 222
        else if (enrollmentId == OTHER_ACTIVITY) {
            def otherEnrollmentVolunteer = createVolunteer(USER_3_NAME, USER_3_USERNAME + "_t119", "user3_t119@mail.com", AuthUser.Type.NORMAL, User.State.APPROVED)
            def otherEnrollment = createParticipationEnrollment(otherEnrollmentVolunteer, otherShift)
            return otherEnrollment.id
        }
        else
            return null
    }

    def getActivityId(activityId) {
        if (activityId == EXIST)
            return activity.id
        else if (activityId == NO_EXIST)
            return 222
        else
            return null
    }

    def getShiftId(shiftId) {
        if (shiftId == EXIST)
            return shift.id
        else if (shiftId == NO_EXIST)
            return 333
        else if (shiftId == OTHER_ACTIVITY)
            return otherShift.id
        else
            return null
    }

    def getParticipationDto(value, participationDto) {
        if (value == EXIST) {
            return participationDto
        }
        return null
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
