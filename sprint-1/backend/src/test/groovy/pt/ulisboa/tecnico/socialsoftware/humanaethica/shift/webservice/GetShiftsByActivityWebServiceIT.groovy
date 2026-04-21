package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.webservice

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GetShiftsByActivityWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def otherActivity

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 5, ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)

        createShift(activity, createShiftDto(SHIFT_NAME_1, IN_TWO_DAYS.plusHours(1), IN_TWO_DAYS.plusHours(10), 2))
        createShift(activity, createShiftDto(SHIFT_NAME_2, IN_TWO_DAYS.plusHours(12), IN_THREE_DAYS.minusHours(1), 3))
        createShift(otherActivity, createShiftDto(SHIFT_NAME_1, IN_TWO_DAYS.plusHours(1), IN_TWO_DAYS.plusHours(6), 1))
    }

    def 'non authenticated user gets two shifts'() {
        when:
        def response = getActivityShifts(activity.id)

        then:
        response.size() == 2
        response.get(0).name == SHIFT_NAME_1
        response.get(1).name == SHIFT_NAME_2
        response.get(0).participantsLimit == 2
        response.get(1).participantsLimit == 3
        response.every { it.activityId == activity.id }
    }

    def 'member gets two shifts'() {
        given:
        demoMemberLogin()

        when:
        def response = getActivityShifts(activity.id)

        then:
        response.size() == 2
        response.get(0).name == SHIFT_NAME_1
        response.get(1).name == SHIFT_NAME_2
    }

    def 'volunteer gets two shifts'() {
        given:
        demoVolunteerLogin()

        when:
        def response = getActivityShifts(activity.id)

        then:
        response.size() == 2
        response.get(0).name == SHIFT_NAME_1
        response.get(1).name == SHIFT_NAME_2
    }

    def 'admin gets two shifts'() {
        given:
        demoAdminLogin()

        when:
        def response = getActivityShifts(activity.id)

        then:
        response.size() == 2
        response.get(0).name == SHIFT_NAME_1
        response.get(1).name == SHIFT_NAME_2
    }

    def 'activity does not exist'() {
        when:
        getActivityShifts(222)

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
    }

    def getActivityShifts(Integer activityId) {
        webClient.get()
                .uri('/activities/' + activityId + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()
    }

    def createShift(Activity activity, ShiftDto shiftDto) {
        def shift = new Shift(activity, shiftDto)
        shiftRepository.save(shift)
    }
}
