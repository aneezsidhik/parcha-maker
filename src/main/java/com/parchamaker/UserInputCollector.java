package com.parchamaker;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class UserInputCollector {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy");
    private final Scanner scanner = new Scanner(System.in);

    public TaleemConfig collect() {
        System.out.println("=== Taleem PDF Generator ===\n");

        LocalDate startDate = promptDate("Start date (e.g. 12 April 2026): ");
        int numWeeks = promptInt("Number of weeks: ", 1, 52);
        String timeFrom = prompt("Default time from (e.g. 3 PM): ");
        String timeTo = prompt("Default time to (e.g. 4 PM): ");
        String contactName = prompt("Contact person name: ");

        System.out.println("Address lines (enter a blank line when done):");
        List<String> addressLines = new ArrayList<>();
        while (true) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) break;
            addressLines.add(line);
        }

        String telephone = prompt("Telephone number: ");

        Optional<LocalDate> timeChangeDate = Optional.empty();
        String newTimeFrom = timeFrom;
        String newTimeTo = timeTo;

        System.out.print("Is there a time change at any point? (y/n): ");
        String tc = scanner.nextLine().trim().toLowerCase();
        if (tc.equals("y") || tc.equals("yes")) {
            timeChangeDate = Optional.of(promptDate("Time changes from date (e.g. 10 May 2026): "));
            newTimeFrom = prompt("New time from (e.g. 2 PM): ");
            newTimeTo = prompt("New time to (e.g. 3 PM): ");
        }

        return new TaleemConfig(startDate, numWeeks, timeFrom, timeTo,
                contactName, addressLines, telephone,
                timeChangeDate, newTimeFrom, newTimeTo);
    }

    private String prompt(String message) {
        System.out.print(message);
        return scanner.nextLine().trim();
    }

    private LocalDate promptDate(String message) {
        while (true) {
            System.out.print(message);
            String input = scanner.nextLine().trim();
            try {
                return LocalDate.parse(input, DATE_FMT);
            } catch (DateTimeParseException e) {
                System.out.println("  Invalid date. Use format: D Month YYYY (e.g. 12 April 2026)");
            }
        }
    }

    private int promptInt(String message, int min, int max) {
        while (true) {
            System.out.print(message);
            try {
                int val = Integer.parseInt(scanner.nextLine().trim());
                if (val >= min && val <= max) return val;
                System.out.printf("  Enter a number between %d and %d%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a valid number.");
            }
        }
    }
}
