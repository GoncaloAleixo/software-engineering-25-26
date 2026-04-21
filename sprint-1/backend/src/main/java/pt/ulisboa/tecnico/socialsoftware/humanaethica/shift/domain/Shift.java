package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_ACTIVITY_PARTICIPANTS_LIMIT_EXCEEDED;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_DATES_OUTSIDE_ACTIVITY_PERIOD;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_ACTIVITY_NOT_APPROVED;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_NAME_INVALID;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_INVALID;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_START_AFTER_END;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

@Entity
@Table(name = "shift")
public class Shift {
    private static final int MIN_STRING_SIZE = 20;
    private static final int MAX_STRING_SIZE = 200;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String name;

    private LocalDateTime startingDate;

    private LocalDateTime endingDate;

    private Integer participantsLimit;

    @ManyToOne
    private Activity activity;

    @ManyToMany(mappedBy = "shifts")
    private List<Enrollment> enrollments = new ArrayList<>();

    @OneToMany(mappedBy = "shift")
    private List<Participation> participations = new ArrayList<>();

    public Shift() {
    }

    public Shift(Activity activity, ShiftDto shiftDto) {
        setActivity(activity);
        setName(shiftDto.getName());
        setStartingDate(DateHandler.toLocalDateTime(shiftDto.getStartingDate()));
        setEndingDate(DateHandler.toLocalDateTime(shiftDto.getEndingDate()));
        setParticipantsLimit(shiftDto.getParticipantsLimit());

        verifyInvariants();
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public LocalDateTime getStartingDate() {
        return startingDate;
    }

    public void setStartingDate(LocalDateTime startingDate) {
        this.startingDate = startingDate;
    }

    public LocalDateTime getEndingDate() {
        return endingDate;
    }

    public void setEndingDate(LocalDateTime endingDate) {
        this.endingDate = endingDate;
    }

    public Integer getParticipantsLimit() {
        return participantsLimit;
    }

    public void setParticipantsLimit(Integer participantsLimit) {
        this.participantsLimit = participantsLimit;
    }

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
        this.activity.addShift(this);
    }

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }

    public void addEnrollment(Enrollment enrollment) {
        this.enrollments.add(enrollment);
    }

    public void removeEnrollment(Enrollment enrollment) {
        this.enrollments.remove(enrollment);
    }

    public List<Participation> getParticipations() {
        return participations;
    }

    public void addParticipation(Participation participation) {
        this.participations.add(participation);
    }

    public void deleteParticipation(Participation participation) {
        this.participations.remove(participation);
    }

    public int getNumberOfParticipatingVolunteers() {
        return this.participations.size();
    }

    private void verifyInvariants() {
        nameIsValid();
        startBeforeEnd();
        shiftDatesWithinActivityPeriod();
        participantsLimitGreaterThanZero();
        activityStateIsApproved();
        totalShiftsParticipantsLimitWithinActivityLimit();
    }

    private void nameIsValid() {
        if (this.name == null || this.name.length() < MIN_STRING_SIZE || this.name.length() > MAX_STRING_SIZE) {
            throw new HEException(SHIFT_NAME_INVALID);
        }
    }

    private void startBeforeEnd() {
        if (this.startingDate == null || this.endingDate == null || !this.startingDate.isBefore(this.endingDate)) {
            throw new HEException(SHIFT_START_AFTER_END);
        }
    }

    private void shiftDatesWithinActivityPeriod() {
        if (this.startingDate.isBefore(this.activity.getStartingDate()) ||
                this.endingDate.isAfter(this.activity.getEndingDate())) {
            throw new HEException(SHIFT_DATES_OUTSIDE_ACTIVITY_PERIOD);
        }
    }

    private void participantsLimitGreaterThanZero() {
        if (this.participantsLimit == null || this.participantsLimit <= 0) {
            throw new HEException(SHIFT_PARTICIPANTS_LIMIT_INVALID);
        }
    }

    private void activityStateIsApproved() {
        if (this.activity.getState() != Activity.State.APPROVED) {
            throw new HEException(SHIFT_ACTIVITY_NOT_APPROVED);
        }
    }

    private void totalShiftsParticipantsLimitWithinActivityLimit() {
        int totalShiftParticipantsLimit = this.activity.getShifts().stream()
                .filter(Objects::nonNull)
                .filter(shift -> shift != this)
                .map(Shift::getParticipantsLimit)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum() + this.participantsLimit;

        if (totalShiftParticipantsLimit > this.activity.getParticipantsNumberLimit()) {
            throw new HEException(SHIFT_ACTIVITY_PARTICIPANTS_LIMIT_EXCEEDED);
        }
    }
}
