package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain;

import jakarta.persistence.*;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer;

import java.time.LocalDateTime;
import java.util.Objects;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

@Entity
public class Participation {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @Column(name = "id", nullable = false)
    private Integer id;
    private LocalDateTime acceptanceDate;
    private Integer volunteerRating;
    private Integer memberRating;
    private String volunteerReview;
    private String memberReview;



    @ManyToOne
    private Shift shift;
    @ManyToOne
    private Enrollment enrollment;

    public Participation() {}

    public Participation(Enrollment enrollment, Shift shift, ParticipationDto participationDto) {
        setEnrollment(enrollment);
        setShift(shift);
        setAcceptanceDate(LocalDateTime.now());
        setMemberRating(participationDto.getMemberRating());
        setMemberReview(participationDto.getMemberReview());
        setVolunteerRating(participationDto.getVolunteerRating());
        setVolunteerReview(participationDto.getVolunteerReview());



        verifyInvariants();
    }

    public void memberRating(ParticipationDto participationDto){
        setMemberRating(participationDto.getMemberRating());
        setMemberReview(participationDto.getMemberReview());
        verifyInvariants();
    }

    public void volunteerRating(ParticipationDto participationDto){
        setVolunteerRating(participationDto.getVolunteerRating());
        setVolunteerReview(participationDto.getVolunteerReview());
        verifyInvariants();
    }

    public void delete(){
        if (shift != null) {
            shift.deleteParticipation(this);
        }
        if (enrollment != null) {
            Enrollment currentEnrollment = enrollment;
            this.enrollment = null;
            currentEnrollment.removeParticipation(this);
        }
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }


    public LocalDateTime getAcceptanceDate() {
        return acceptanceDate;
    }

    public void setAcceptanceDate(LocalDateTime acceptanceDate) {
        this.acceptanceDate = acceptanceDate;
    }

    public Integer getVolunteerRating() {
        return volunteerRating;
    }

    public void setVolunteerRating(Integer rating) {
        this.volunteerRating = rating;
    }

    public Integer getMemberRating() {
        return memberRating;
    }

    public void setMemberRating(Integer rating) {
        this.memberRating = rating;
    }

    public String getVolunteerReview() {
        return volunteerReview;
    }

    public void setVolunteerReview(String volunteerReview) {
        this.volunteerReview = volunteerReview;
    }

    public String getMemberReview() {
        return memberReview;
    }

    public void setMemberReview(String memberReview) {
        this.memberReview = memberReview;
    }

    public Activity getActivity() {
        return this.shift == null ? null : this.shift.getActivity();
    }

    public Volunteer getVolunteer() {
        return this.enrollment == null ? null : this.enrollment.getVolunteer();
    }

    public Enrollment getEnrollment() {
        return enrollment;
    }

    public void setEnrollment(Enrollment enrollment) {
        this.enrollment = enrollment;
        if (this.enrollment != null) {
            this.enrollment.addParticipation(this);
        }
    }

    public Shift getShift() {
        return shift;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
        if (this.shift != null) {
            this.shift.addParticipation(this);
        }
    }

    private void verifyInvariants() {
        enrollmentMustContainShift();
        participateOnce();
        numberOfParticipantsLessOrEqualLimit();
        acceptanceAfterDeadline();
        ratingAfterEnd();
        ratingBetweenOneAndFive();
        reviewSizeIsCorrect();
    }

    private void enrollmentMustContainShift() {
        if (this.enrollment == null || this.shift == null) return;

        var enrollmentShifts = this.enrollment.getShifts();
        if (enrollmentShifts == null) {
            throw new HEException(PARTICIPATION_SHIFT_NOT_IN_ENROLLMENT);
        }

        boolean enrollmentContainsShift = enrollmentShifts.stream()
                .anyMatch(enrollmentShift -> sameShift(enrollmentShift, this.shift));

        if (!enrollmentContainsShift) {
            throw new HEException(PARTICIPATION_SHIFT_NOT_IN_ENROLLMENT);
        }
    }

    private boolean sameShift(Shift first, Shift second) {
        if (first == second) return true;
        if (first == null || second == null) return false;

        Integer firstId = first.getId();
        Integer secondId = second.getId();

        return firstId != null && secondId != null && Objects.equals(firstId, secondId);
    }

    private void participateOnce() {
        Activity activity = this.getActivity();
        if (activity == null) return;

        Volunteer thisVolunteer = this.getVolunteer();
        if (thisVolunteer == null) return;

        if (activity.getParticipations().stream()
                .anyMatch(participation -> participation != this &&
                        sameVolunteer(participation.getVolunteer(), thisVolunteer))) {
            throw new HEException(PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING);
        }
    }

    private boolean sameVolunteer(Volunteer first, Volunteer second) {
        if (first == second) return true;
        if (first == null || second == null) return false;

        Integer firstId = first.getId();
        Integer secondId = second.getId();

        return firstId != null && secondId != null && Objects.equals(firstId, secondId);
    }

    private void numberOfParticipantsLessOrEqualLimit() {
        if (this.shift != null && this.shift.getNumberOfParticipatingVolunteers() > this.shift.getParticipantsLimit()) {
            throw new HEException(PARTICIPATION_IS_FULL);
        }
    }

    private void acceptanceAfterDeadline() {
        Activity activity = this.getActivity();
        if (activity != null && this.acceptanceDate.isBefore(activity.getApplicationDeadline())) {
            throw new HEException(PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE);
        }
    }

    private void ratingAfterEnd() {
        Activity activity = this.getActivity();
        if (activity != null && (volunteerRating != null || memberRating != null) && LocalDateTime.now().isBefore(activity.getEndingDate())) {
            throw new HEException(PARTICIPATION_RATING_BEFORE_END);
        }
    }


    private void ratingBetweenOneAndFive() {
        if (volunteerRating != null && (volunteerRating < 1 || volunteerRating > 5)) {
            throw new HEException(PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE, volunteerRating);
        }

        if (memberRating != null && (memberRating < 1 || memberRating > 5)) {
            throw new HEException(PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE, memberRating);
        }
    }

    private void reviewSizeIsCorrect() {
        if (volunteerReview != null && (volunteerReview.length() < 10 || volunteerReview.length() > 100)) {
            throw new HEException(PARTICIPATION_REVIEW_LENGTH_INVALID, volunteerReview.length());
        }

        if (memberReview != null && (memberReview.length() < 10 || memberReview.length() > 100)) {
            throw new HEException(PARTICIPATION_REVIEW_LENGTH_INVALID, memberReview.length());
        }
    }
}
