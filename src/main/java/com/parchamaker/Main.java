package com.parchamaker;

import java.time.LocalDate;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        TaleemConfig config = new UserInputCollector().collect();
        Set<LocalDate> eventDates = new WembleyEventScraper().fetchEventDates();

        String outputPath = "taleem_output.pdf";
        try {
            new TaleemPdfGenerator().generatePdf(config, eventDates, outputPath);
            System.out.println("PDF saved to: " + outputPath);
        } catch (Exception e) {
            System.err.println("Failed to generate PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
