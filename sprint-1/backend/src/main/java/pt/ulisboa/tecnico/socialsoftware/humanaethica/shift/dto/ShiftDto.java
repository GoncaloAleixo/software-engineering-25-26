package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler;

public class ShiftDto {

    private Integer id;
    private Integer activityId;
    private String name;
    private String startingDate;
    private String endingDate;
    private Integer participantsLimit;

    public ShiftDto() {
    }

    public ShiftDto(Shift shift) {
        this.id = shift.getId();
        this.activityId = shift.getActivity().getId();
        this.name = shift.getName();
        this.startingDate = DateHandler.toISOString(shift.getStartingDate());
        this.endingDate = DateHandler.toISOString(shift.getEndingDate());
        this.participantsLimit = shift.getParticipantsLimit();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getActivityId() {
        return activityId;
    }

    public void setActivityId(Integer activityId) {
        this.activityId = activityId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getStartingDate() {
        return startingDate;
    }

    public void setStartingDate(String startingDate) {
        this.startingDate = startingDate;
    }

    public String getEndingDate() {
        return endingDate;
    }

    public void setEndingDate(String endingDate) {
        this.endingDate = endingDate;
    }

    public Integer getParticipantsLimit() {
        return participantsLimit;
    }

    public void setParticipantsLimit(Integer participantsLimit) {
        this.participantsLimit = participantsLimit;
    }
}
