package com.parchamaker;

import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle;
import com.tom_roush.pdfbox.pdmodel.font.PDFont;
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font;

import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TaleemPdfGenerator {

    // Light grey used for header/note backgrounds (183/255)
    private static final float GREY = 183f / 255f;

    private static final DateTimeFormatter ROW_DATE_FMT = DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH);

    private static final float COL_DATE    = 0.18f;
    private static final float COL_NOTE    = 0.18f;
    private static final float COL_TIME    = 0.22f;
    private static final float COL_CONTACT = 0.42f;

    private static final float HEADER_HEIGHT = 22f;
    private static final float ROW_HEIGHT    = 28f;
    private static final float DATA_HEIGHT   = 6 * ROW_HEIGHT; // fixed data area; row height scales to this
    private static final float PADDING       = 4f;

    private static final List<String> RULES = Arrays.asList(
            "* Do not obstruct driveways when parking",
            "* Do not disturb neighbours upon arrival and while leaving",
            "* Switch off mobile phones during Taleem",
            "* Please park carefully during the event days"
    );

    public void generatePdf(TaleemConfig config, Set<LocalDate> eventDates, OutputStream out) throws IOException {
        PDDocument doc = new PDDocument();
        try {
            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            PDFont regular = PDType1Font.HELVETICA;
            PDFont bold    = PDType1Font.HELVETICA_BOLD;

            float pageWidth  = PDRectangle.A4.getWidth();
            float pageHeight = PDRectangle.A4.getHeight();
            float margin     = 36f;
            float tableWidth = pageWidth - 2 * margin;

            List<RowData> rows = buildRows(config, eventDates);
            float rowHeight   = DATA_HEIGHT / rows.size();
            float tableHeight = HEADER_HEIGHT + DATA_HEIGHT;
            float titleHeight = 20f + 4f; // font size + gap

            float totalContent = 3 * (titleHeight + tableHeight);
            float gap = (pageHeight - 2 * margin - totalContent) / 2f;
            if (gap < 8f) gap = 8f;

            PDPageContentStream cs = new PDPageContentStream(doc, page);
            try {
                float y = pageHeight - margin;
                for (int copy = 0; copy < 3; copy++) {
                    float titleSize = 20f;
                    String title = "Ladies Taleem";
                    float titleWidth = bold.getStringWidth(title) / 1000f * titleSize;
                    float titleX = margin + (tableWidth - titleWidth) / 2f;
                    y -= titleSize;
                    drawText(cs, bold, titleSize, titleX, y, title);
                    y -= 4f;

                    drawTable(cs, regular, bold, rows, config, margin, y, tableWidth, rowHeight);
                    y -= tableHeight;
                    if (copy < 2) y -= gap;
                }
            } finally {
                cs.close();
            }

            doc.save(out);
        } finally {
            doc.close();
        }
    }

    private void drawTable(PDPageContentStream cs, PDFont regular, PDFont bold,
                           List<RowData> rows, TaleemConfig config,
                           float x, float topY, float tableWidth, float rowHeight) throws IOException {

        float colDate    = tableWidth * COL_DATE;
        float colNote    = tableWidth * COL_NOTE;
        float colTime    = tableWidth * COL_TIME;
        float colContact = tableWidth * COL_CONTACT;
        float tableHeight = HEADER_HEIGHT + rows.size() * rowHeight;
        float fontSize    = 9f;

        // Outer border
        drawRect(cs, x, topY - tableHeight, tableWidth, tableHeight);

        // Header background
        cs.setNonStrokingColor(GREY, GREY, GREY);
        cs.addRect(x, topY - HEADER_HEIGHT, tableWidth, HEADER_HEIGHT);
        cs.fill();
        cs.setNonStrokingColor(0f, 0f, 0f);

        drawHLine(cs, x, topY - HEADER_HEIGHT, tableWidth);

        drawCenteredText(cs, bold, fontSize, x,                              topY - HEADER_HEIGHT, colDate,    HEADER_HEIGHT, "Date");
        drawCenteredText(cs, bold, fontSize, x + colDate,                    topY - HEADER_HEIGHT, colNote,    HEADER_HEIGHT, "Note");
        drawCenteredText(cs, bold, fontSize, x + colDate + colNote,          topY - HEADER_HEIGHT, colTime,    HEADER_HEIGHT, "Time");
        drawCenteredText(cs, bold, fontSize, x + colDate + colNote + colTime,topY - HEADER_HEIGHT, colContact, HEADER_HEIGHT, "Contact");

        // Data rows
        float rowTop = topY - HEADER_HEIGHT;
        for (int i = 0; i < rows.size(); i++) {
            RowData row = rows.get(i);
            float rowY = rowTop - (i + 1) * rowHeight;

            if (i < rows.size() - 1) drawHLine(cs, x, rowY, tableWidth - colContact);

            drawCenteredText(cs, regular, fontSize, x,                     rowY, colDate, rowHeight, row.date);
            if (!row.note.isEmpty()) {
                cs.setNonStrokingColor(GREY, GREY, GREY);
                cs.addRect(x + colDate, rowY, colNote, rowHeight);
                cs.fill();
                cs.setNonStrokingColor(0f, 0f, 0f);
                drawCenteredText(cs, regular, fontSize, x + colDate,       rowY, colNote, rowHeight, row.note);
                drawHLine(cs, x + colDate, rowY, colNote);
            }
            drawCenteredText(cs, regular, fontSize, x + colDate + colNote, rowY, colTime, rowHeight, row.time);
        }

        // Vertical dividers (full height)
        float vBottom = topY - tableHeight;
        drawVLine(cs, x + colDate,                    vBottom, tableHeight);
        drawVLine(cs, x + colDate + colNote,           vBottom, tableHeight);
        drawVLine(cs, x + colDate + colNote + colTime, vBottom, tableHeight);

        // Contact column
        drawContactColumn(cs, regular, bold, config,
                x + colDate + colNote + colTime, topY, colContact, tableHeight, rows.size(), rowHeight);
    }

    private void drawContactColumn(PDPageContentStream cs, PDFont regular, PDFont bold,
                                   TaleemConfig config, float colX, float topY,
                                   float colWidth, float tableHeight, int numRows,
                                   float rowHeight) throws IOException {
        float fontSize = 9f;
        float lineH    = 11f;
        float innerX   = colX + PADDING;
        float maxWidth = colWidth - 2 * PADDING;

        // Contact info in top 2 rows
        float contactY = topY - HEADER_HEIGHT - PADDING - fontSize;

        String name = config.getContactName().toUpperCase();
        float nameW = bold.getStringWidth(name) / 1000f * fontSize;
        drawText(cs, bold, fontSize, colX + (colWidth - nameW) / 2f, contactY, name);
        contactY -= lineH;

        for (String line : config.getAddressLines()) {
            String ul = line.toUpperCase();
            float lw = regular.getStringWidth(ul) / 1000f * fontSize;
            drawText(cs, regular, fontSize, colX + (colWidth - lw) / 2f, contactY, ul);
            contactY -= lineH;
        }

        if (!config.getTelephone().isEmpty()) {
            float tw = regular.getStringWidth(config.getTelephone()) / 1000f * fontSize;
            drawText(cs, regular, fontSize, colX + (colWidth - tw) / 2f, contactY, config.getTelephone());
        }

        // Separator + Rules heading at row-3 boundary
        float rulesTopY = topY - HEADER_HEIGHT - 2 * ROW_HEIGHT;
        drawHLine(cs, colX, rulesTopY, colWidth);

        cs.setNonStrokingColor(GREY, GREY, GREY);
        cs.addRect(colX, rulesTopY - HEADER_HEIGHT, colWidth, HEADER_HEIGHT);
        cs.fill();
        cs.setNonStrokingColor(0f, 0f, 0f);
        drawHLine(cs, colX, rulesTopY - HEADER_HEIGHT, colWidth);

        float rulesY = rulesTopY - PADDING - fontSize;
        String heading = "Rules";
        float hw = bold.getStringWidth(heading) / 1000f * (fontSize + 1f);
        drawText(cs, bold, fontSize + 1f, colX + (colWidth - hw) / 2f, rulesY, heading);
        rulesY -= lineH + 8f;

        for (String rule : RULES) {
            List<String> wrapped = wrapText(rule, regular, fontSize, maxWidth);
            for (String wline : wrapped) {
                drawText(cs, regular, fontSize, innerX, rulesY, wline);
                rulesY -= lineH;
            }
            rulesY -= 2f;
        }
    }

    private List<RowData> buildRows(TaleemConfig config, Set<LocalDate> eventDates) {
        List<RowData> rows = new ArrayList<>();
        LocalDate date = config.getStartDate();
        for (int i = 0; i < config.getNumWeeks(); i++) {
            boolean isEventDay  = eventDates.contains(date);
            boolean isTimeChange = config.getTimeChangeDate().isPresent()
                    && date.equals(config.getTimeChangeDate().get());

            String note = "";
            if (isEventDay)   note = "Event day";
            if (isTimeChange) note = note.isEmpty() ? "Time change" : note + " / Time change";

            String timeStr;
            if (config.getTimeChangeDate().isPresent() && !date.isBefore(config.getTimeChangeDate().get())) {
                timeStr = config.getNewTimeFrom() + " — " + config.getNewTimeTo();
            } else {
                timeStr = config.getTimeFrom() + " — " + config.getTimeTo();
            }

            rows.add(new RowData(date.format(ROW_DATE_FMT), note, timeStr));
            date = date.plusWeeks(1);
        }
        return rows;
    }

    // --- Drawing helpers ---

    private void drawText(PDPageContentStream cs, PDFont font, float size,
                          float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(text);
        cs.endText();
    }

    private void drawCenteredText(PDPageContentStream cs, PDFont font, float size,
                                  float cellX, float cellY, float cellW, float cellH,
                                  String text) throws IOException {
        float textWidth = font.getStringWidth(text) / 1000f * size;
        float tx = cellX + (cellW - textWidth) / 2f;
        float ty = cellY + (cellH - size) / 2f;
        drawText(cs, font, size, tx, ty, text);
    }

    private void drawRect(PDPageContentStream cs, float x, float y, float w, float h) throws IOException {
        cs.setStrokingColor(0f, 0f, 0f);
        cs.addRect(x, y, w, h);
        cs.stroke();
    }

    private void drawHLine(PDPageContentStream cs, float x, float y, float w) throws IOException {
        cs.setStrokingColor(0f, 0f, 0f);
        cs.moveTo(x, y);
        cs.lineTo(x + w, y);
        cs.stroke();
    }

    private void drawVLine(PDPageContentStream cs, float x, float y, float h) throws IOException {
        cs.setStrokingColor(0f, 0f, 0f);
        cs.moveTo(x, y);
        cs.lineTo(x, y + h);
        cs.stroke();
    }

    private List<String> wrapText(String text, PDFont font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String test = current.length() == 0 ? word : current + " " + word;
            float w = font.getStringWidth(test) / 1000f * fontSize;
            if (w > maxWidth && current.length() > 0) {
                lines.add(current.toString());
                current = new StringBuilder(word);
            } else {
                current = new StringBuilder(test);
            }
        }
        if (current.length() > 0) lines.add(current.toString());
        return lines;
    }

    static class RowData {
        final String date, note, time;
        RowData(String date, String note, String time) {
            this.date = date; this.note = note; this.time = time;
        }
    }
}
