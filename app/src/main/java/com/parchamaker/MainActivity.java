package com.parchamaker;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final String PREFS = "taleem_form";
    private static final String PDF_NAME = "taleem_output.pdf";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private Button startDateBtn, timeFromBtn, timeToBtn, changeDateBtn, newTimeFromBtn, newTimeToBtn;
    private Button generateBtn, openBtn, shareBtn;
    private EditText weeksInput, nameInput, addressInput, phoneInput;
    private CheckBox timeChangeCheck;
    private View timeChangeGroup;
    private ProgressBar progress;
    private TextView statusText;

    private LocalDate startDate = LocalDate.now();
    private LocalDate changeDate = LocalDate.now();
    private File lastPdf;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PDFBoxResourceLoader.init(getApplicationContext());
        setContentView(R.layout.activity_main);

        startDateBtn = findViewById(R.id.start_date);
        weeksInput = findViewById(R.id.num_weeks);
        timeFromBtn = findViewById(R.id.time_from);
        timeToBtn = findViewById(R.id.time_to);
        nameInput = findViewById(R.id.contact_name);
        addressInput = findViewById(R.id.address);
        phoneInput = findViewById(R.id.telephone);
        timeChangeCheck = findViewById(R.id.time_change);
        timeChangeGroup = findViewById(R.id.time_change_group);
        changeDateBtn = findViewById(R.id.change_date);
        newTimeFromBtn = findViewById(R.id.new_time_from);
        newTimeToBtn = findViewById(R.id.new_time_to);
        generateBtn = findViewById(R.id.generate);
        openBtn = findViewById(R.id.open_pdf);
        shareBtn = findViewById(R.id.share_pdf);
        progress = findViewById(R.id.progress);
        statusText = findViewById(R.id.status);

        restoreForm();

        startDateBtn.setOnClickListener(v -> pickDate(startDate, d -> { startDate = d; startDateBtn.setText(d.format(DATE_FMT)); }));
        changeDateBtn.setOnClickListener(v -> pickDate(changeDate, d -> { changeDate = d; changeDateBtn.setText(d.format(DATE_FMT)); }));
        for (Button b : new Button[]{timeFromBtn, timeToBtn, newTimeFromBtn, newTimeToBtn}) {
            b.setOnClickListener(v -> pickTime(b));
        }
        timeChangeCheck.setOnCheckedChangeListener((c, checked) ->
                timeChangeGroup.setVisibility(checked ? View.VISIBLE : View.GONE));

        generateBtn.setOnClickListener(v -> generate());
        openBtn.setOnClickListener(v -> openPdf());
        shareBtn.setOnClickListener(v -> sharePdf());
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    // --- Pickers ---

    private interface DateCallback { void onDate(LocalDate d); }

    private void pickDate(LocalDate initial, DateCallback cb) {
        new DatePickerDialog(this,
                (view, y, m, d) -> cb.onDate(LocalDate.of(y, m + 1, d)),
                initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    private void pickTime(Button target) {
        LocalTime initial = parseTime(target.getText().toString());
        new TimePickerDialog(this,
                (view, h, m) -> target.setText(formatTime(LocalTime.of(h, m))),
                initial.getHour(), initial.getMinute(), false).show();
    }

    /** Formats as "3 PM" or "3:30 PM", matching the original console input style. */
    static String formatTime(LocalTime t) {
        String pattern = t.getMinute() == 0 ? "h a" : "h:mm a";
        return t.format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)).toUpperCase(Locale.ENGLISH);
    }

    private static LocalTime parseTime(String s) {
        for (String p : new String[]{"h a", "h:mm a"}) {
            try {
                return LocalTime.parse(s.toUpperCase(Locale.ENGLISH),
                        DateTimeFormatter.ofPattern(p, Locale.ENGLISH));
            } catch (Exception ignored) {}
        }
        return LocalTime.of(15, 0);
    }

    // --- Generate ---

    private void generate() {
        int weeks;
        try {
            weeks = Integer.parseInt(weeksInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            weeks = -1;
        }
        if (weeks < 1 || weeks > 52) {
            weeksInput.setError("Enter a number between 1 and 52");
            return;
        }
        if (nameInput.getText().toString().trim().isEmpty()) {
            nameInput.setError("Required");
            return;
        }

        List<String> addressLines = new ArrayList<>();
        for (String line : addressInput.getText().toString().split("\n")) {
            if (!line.trim().isEmpty()) addressLines.add(line.trim());
        }

        String timeFrom = timeFromBtn.getText().toString();
        String timeTo = timeToBtn.getText().toString();
        boolean hasChange = timeChangeCheck.isChecked();

        TaleemConfig config = new TaleemConfig(
                startDate, weeks, timeFrom, timeTo,
                nameInput.getText().toString().trim(), addressLines,
                phoneInput.getText().toString().trim(),
                hasChange ? Optional.of(changeDate) : Optional.empty(),
                hasChange ? newTimeFromBtn.getText().toString() : timeFrom,
                hasChange ? newTimeToBtn.getText().toString() : timeTo);

        saveForm();
        setBusy(true, "Fetching Wembley Stadium events…");

        executor.execute(() -> {
            Set<LocalDate> eventDates;
            String warning = null;
            try {
                eventDates = new WembleyEventScraper().fetchEventDates();
            } catch (WembleyEventScraper.FetchException e) {
                eventDates = Collections.emptySet();
                warning = "Couldn't reach Wembley events — event days not marked.";
            }
            final int eventCount = eventDates.size();
            final String warn = warning;
            main.post(() -> statusText.setText("Generating PDF…"));

            File out = new File(getCacheDir(), "pdfs/" + PDF_NAME);
            //noinspection ResultOfMethodCallIgnored
            out.getParentFile().mkdirs();
            try (OutputStream os = new FileOutputStream(out)) {
                new TaleemPdfGenerator().generatePdf(config, eventDates, os);
                main.post(() -> {
                    lastPdf = out;
                    String msg = warn != null ? warn
                            : String.format(Locale.ENGLISH, "PDF ready. Found %d event date(s).", eventCount);
                    setBusy(false, msg);
                    openBtn.setEnabled(true);
                    shareBtn.setEnabled(true);
                    openPdf();
                });
            } catch (Exception e) {
                main.post(() -> setBusy(false, "Failed to generate PDF: " + e.getMessage()));
            }
        });
    }

    private void setBusy(boolean busy, String status) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        generateBtn.setEnabled(!busy);
        statusText.setText(status);
    }

    // --- Open / share ---

    private Uri pdfUri() {
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", lastPdf);
    }

    private void openPdf() {
        if (lastPdf == null) return;
        Intent i = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(pdfUri(), "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No PDF viewer installed — use Share instead", Toast.LENGTH_LONG).show();
        }
    }

    private void sharePdf() {
        if (lastPdf == null) return;
        Intent i = new Intent(Intent.ACTION_SEND)
                .setType("application/pdf")
                .putExtra(Intent.EXTRA_STREAM, pdfUri())
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, "Share Taleem PDF"));
    }

    // --- Persist form between launches ---

    private void saveForm() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("weeks", weeksInput.getText().toString())
                .putString("timeFrom", timeFromBtn.getText().toString())
                .putString("timeTo", timeToBtn.getText().toString())
                .putString("name", nameInput.getText().toString())
                .putString("address", addressInput.getText().toString())
                .putString("phone", phoneInput.getText().toString())
                .apply();
    }

    private void restoreForm() {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        startDateBtn.setText(startDate.format(DATE_FMT));
        changeDateBtn.setText(changeDate.format(DATE_FMT));
        weeksInput.setText(p.getString("weeks", "4"));
        timeFromBtn.setText(p.getString("timeFrom", "3 PM"));
        timeToBtn.setText(p.getString("timeTo", "4 PM"));
        newTimeFromBtn.setText(p.getString("timeFrom", "3 PM"));
        newTimeToBtn.setText(p.getString("timeTo", "4 PM"));
        nameInput.setText(p.getString("name", ""));
        addressInput.setText(p.getString("address", ""));
        phoneInput.setText(p.getString("phone", ""));
    }
}
