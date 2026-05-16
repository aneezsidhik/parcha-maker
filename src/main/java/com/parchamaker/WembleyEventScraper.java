package com.parchamaker;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WembleyEventScraper {

    private static final String URL = "https://www.wembleystadium.com/events";
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "\\b(\\d{1,2})\\s+(January|February|March|April|May|June|July|August|September|October|November|December)\\s+(\\d{4})\\b",
            Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter PARSE_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    public Set<LocalDate> fetchEventDates() {
        Set<LocalDate> dates = new HashSet<>();
        try {
            System.out.println("Fetching Wembley Stadium events...");
            Document doc = Jsoup.connect(URL)
                    .userAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36")
                    .timeout(15000)
                    .get();

            Elements dateElements = doc.select("time, .event-date, .date, [class*='date'], [class*='event']");
            for (Element el : dateElements) {
                tryParseDate(el.text().trim(), dates);
                String datetime = el.attr("datetime");
                if (!datetime.isEmpty()) tryParseDate(datetime, dates);
            }

            if (dates.isEmpty()) {
                Matcher m = DATE_PATTERN.matcher(doc.body().text());
                while (m.find()) {
                    tryParseDate(m.group(), dates);
                }
            }

            System.out.printf("Found %d event date(s) on Wembley Stadium calendar.%n", dates.size());
        } catch (Exception e) {
            System.out.println("Warning: Could not fetch Wembley events (" + e.getMessage() + "). Event days will not be marked.");
        }
        return dates;
    }

    private void tryParseDate(String text, Set<LocalDate> dates) {
        if (text == null || text.trim().isEmpty()) return;
        try {
            if (text.trim().length() >= 10) {
                dates.add(LocalDate.parse(text.trim().substring(0, 10)));
                return;
            }
        } catch (Exception ignored) {}
        Matcher m = DATE_PATTERN.matcher(text);
        while (m.find()) {
            try {
                dates.add(LocalDate.parse(m.group(), PARSE_FMT));
            } catch (DateTimeParseException ignored) {}
        }
    }
}
