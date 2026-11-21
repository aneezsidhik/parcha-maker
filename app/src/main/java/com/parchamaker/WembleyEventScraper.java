package com.parchamaker;

import android.util.Log;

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

    private static final String TAG = "WembleyEventScraper";

    /** Thrown when the events page can't be fetched, so the UI can warn the user. */
    public static class FetchException extends RuntimeException {
        FetchException(Throwable cause) { super(cause); }
    }

    private static final String URL = "https://www.wembleystadium.com/events";
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "\\b(\\d{1,2})\\s+(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\\s+(\\d{4})\\b",
            Pattern.CASE_INSENSITIVE);
    private static final DateTimeFormatter PARSE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public Set<LocalDate> fetchEventDates() {
        Set<LocalDate> dates = new HashSet<>();
        try {
            Document doc = Jsoup.connect(URL)
                    .userAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36")
                    .timeout(15000)
                    .get();

            Elements dateElements = doc.select("time, .event-date, .date, [class*='date'], [class*='event'], [class='small-text']");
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

        } catch (Exception e) {
            Log.w(TAG, "Could not fetch Wembley events; event days will not be marked", e);
            throw new FetchException(e);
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
