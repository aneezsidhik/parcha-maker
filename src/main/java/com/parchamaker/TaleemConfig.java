package com.parchamaker;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class TaleemConfig {
    private final LocalDate startDate;
    private final int numWeeks;
    private final String timeFrom;
    private final String timeTo;
    private final String contactName;
    private final List<String> addressLines;
    private final String telephone;
    private final Optional<LocalDate> timeChangeDate;
    private final String newTimeFrom;
    private final String newTimeTo;

    public TaleemConfig(LocalDate startDate, int numWeeks, String timeFrom, String timeTo,
                        String contactName, List<String> addressLines, String telephone,
                        Optional<LocalDate> timeChangeDate, String newTimeFrom, String newTimeTo) {
        this.startDate = startDate;
        this.numWeeks = numWeeks;
        this.timeFrom = timeFrom;
        this.timeTo = timeTo;
        this.contactName = contactName;
        this.addressLines = addressLines;
        this.telephone = telephone;
        this.timeChangeDate = timeChangeDate;
        this.newTimeFrom = newTimeFrom;
        this.newTimeTo = newTimeTo;
    }

    public LocalDate getStartDate() { return startDate; }
    public int getNumWeeks() { return numWeeks; }
    public String getTimeFrom() { return timeFrom; }
    public String getTimeTo() { return timeTo; }
    public String getContactName() { return contactName; }
    public List<String> getAddressLines() { return addressLines; }
    public String getTelephone() { return telephone; }
    public Optional<LocalDate> getTimeChangeDate() { return timeChangeDate; }
    public String getNewTimeFrom() { return newTimeFrom; }
    public String getNewTimeTo() { return newTimeTo; }
}
