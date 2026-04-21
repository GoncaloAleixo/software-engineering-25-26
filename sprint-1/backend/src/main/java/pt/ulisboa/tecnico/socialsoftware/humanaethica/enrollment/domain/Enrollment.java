package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Entity
public class Enrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private String motivation;
    private LocalDateTime enrollmentDateTime;
    @ManyToOne
    private Volunteer volunteer;
    @ManyToMany
    @JoinTable(
            name = "enrollment_shifts",
            joinColumns = @JoinColumn(name = "enrollment_id"),
            inverseJoinColumns = @JoinColumn(name = "shift_id")
    )
    private List<Shift> shifts = new ArrayList<>();
    @OneToMany(mappedBy = "enrollment")
    private List<Participation> participations = new ArrayList<>();

    public Enrollment() {}

    public Enrollment(Volunteer volunteer, List<Shift> shifts, EnrollmentDto enrollmentDto) {
        setVolunteer(volunteer);
        setShifts(shifts);
        setMotivation(enrollmentDto.getMotivation());
        setEnrollmentDateTime(LocalDateTime.now());

        verifyInvariants();
    }

    public void update(EnrollmentDto enrollmentDto) {  
        setMotivation(enrollmentDto.getMotivation());

        editOrDeleteEnrollmentBeforeDeadline();
        verifyInvariants();
    }

    public void delete(){
        editOrDeleteEnrollmentBeforeDeadline();
        setShifts(new ArrayList<>());
        volunteer.removeEnrollment(this);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMotivation() {
        return motivation;
    }

    public void setMotivation(String motivation) {
        this.motivation = motivation;
    }

    public LocalDateTime getEnrollmentDateTime() {
        return enrollmentDateTime;
    }

    public void setEnrollmentDateTime(LocalDateTime enrollmentDateTime) {
        this.enrollmentDateTime = enrollmentDateTime;
    }

    public Volunteer getVolunteer() {
        return volunteer;
    }

    public void setVolunteer(Volunteer volunteer) {
        this.volunteer = volunteer;
        this.volunteer.addEnrollment(this);
    }

    public List<Participation> getParticipations() {
        return participations;
    }

    public void addParticipation(Participation participation) {
        if (participation != null && !this.participations.contains(participation)) {
            this.participations.add(participation);
        }
    }

    public void removeParticipation(Participation participation) {
        this.participations.remove(participation);
    }

    public List<Shift> getShifts() {
        return shifts;
    }

    public Activity getActivity() {
        return this.shifts.isEmpty() ? null : this.shifts.get(0).getActivity();
    }

    public Integer getActivityId() {
        Activity activity = getActivity();
        return activity == null ? null : activity.getId();
    }

    public void setShifts(List<Shift> shifts) {
        List<Shift> currentShifts = new ArrayList<>(this.shifts);
        currentShifts.forEach(this::removeShift);

        if (shifts != null) {
            shifts.stream()
                    .filter(shift -> shift != null && !this.shifts.contains(shift))
                    .forEach(this::addShift);
        }
    }

    public void addShift(Shift shift) {
        if (shift != null && !this.shifts.contains(shift)) {
            this.shifts.add(shift);
            shift.addEnrollment(this);
        }
    }

    public void removeShift(Shift shift) {
        if (shift != null && this.shifts.remove(shift)) {
            shift.removeEnrollment(this);
        }
    }

    private void verifyInvariants() {
        motivationIsRequired();
        enrollOnce();
        enrollBeforeDeadline();
        shiftsBelongToEnrollmentActivity();
        shiftsDoNotOverlap();
    }

    private void motivationIsRequired() {
        if (this.motivation == null || this.motivation.trim().length() < 10) {
            throw new HEException(ENROLLMENT_REQUIRES_MOTIVATION);
        }
    }

    private void enrollOnce() {
        Activity activity = this.getActivity();
        if (activity == null) return;

        if (this.volunteer.getEnrollments().stream()
                .filter(enrollment -> enrollment != this)
                .map(Enrollment::getActivity)
                .anyMatch(existingActivity -> sameActivity(existingActivity, activity))) {
            throw new HEException(ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED);
        }
    }

    private void enrollBeforeDeadline() {
        Activity activity = this.getActivity();
        if (activity != null && this.enrollmentDateTime.isAfter(activity.getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void editOrDeleteEnrollmentBeforeDeadline() {
        Activity activity = this.getActivity();
        if (activity != null && LocalDateTime.now().isAfter(activity.getApplicationDeadline())) {
            throw new HEException(ENROLLMENT_AFTER_DEADLINE);
        }
    }

    private void shiftsBelongToEnrollmentActivity() {
        if (this.shifts.isEmpty()) return;
        Activity activity = this.shifts.get(0).getActivity();

        if (this.shifts.stream()
                .map(Shift::getActivity)
                .anyMatch(shiftActivity -> !sameActivity(shiftActivity, activity))) {
            throw new HEException(ENROLLMENT_SHIFTS_NOT_IN_ACTIVITY);
        }
    }

    private void shiftsDoNotOverlap() {
        for (int i = 0; i < this.shifts.size(); i++) {
            for (int j = i + 1; j < this.shifts.size(); j++) {
                if (shiftsOverlap(this.shifts.get(i), this.shifts.get(j))) {
                    throw new HEException(ENROLLMENT_SHIFTS_OVERLAP);
                }
            }
        }
    }

    private boolean shiftsOverlap(Shift first, Shift second) {
        return first.getStartingDate().isBefore(second.getEndingDate()) &&
                second.getStartingDate().isBefore(first.getEndingDate());
    }

    private boolean sameActivity(Activity first, Activity second) {
        if (first == second) return true;
        if (first == null || second == null) return false;

        Integer firstId = first.getId();
        Integer secondId = second.getId();

        return firstId != null && secondId != null && Objects.equals(firstId, secondId);
    }
}
