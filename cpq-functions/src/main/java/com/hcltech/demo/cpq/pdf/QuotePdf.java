package com.hcltech.demo.cpq.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class QuotePdf {
    private static final Color NAVY = new Color(20, 48, 72);
    private static final Color BLUE = new Color(19, 114, 180);
    private static final Color MUTED = new Color(83, 107, 127);
    private static final Color PANEL = new Color(234, 242, 247);
    private static final Color STRIPE = new Color(245, 248, 250);
    private static final Color GREEN = new Color(29, 113, 83);
    private static final float LEFT = 54;
    private static final float WIDTH = PDRectangle.A4.getWidth() - 2 * LEFT;
    private static final float BOTTOM = 54;
    private static final float TOP = PDRectangle.A4.getHeight() - 50;
    private static final float TABLE_FONT = 10;
    private static final float LINE = 14;
    private static final float TABLE_HEADER = 24;
    private static final int TERM_MONTHS = 24;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMMM uuuu", Locale.ENGLISH);

    private QuotePdf() {
    }

    static byte[] render(QuotePdfData quote, LocalDate issued) throws IOException {
        try (var document = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            document.getDocumentInformation().setTitle("Business Connectivity Offer");
            try (var layout = new Layout(document)) {
                layout.paragraph("Business Connectivity Offer", 24, layout.bold, NAVY);
                layout.paragraph("Quotation " + quote.reference(), 10, layout.regular, MUTED);
                layout.paragraph("Issue date: " + DATE.format(issued) + "    |    Valid until: "
                    + DATE.format(issued.plusDays(30)), 9, layout.regular, MUTED);
                layout.y -= 10;
                layout.twoColumns("Prepared for", List.of("ACME S.r.l.", "Via Roma 10, Milan, Italy"),
                    "Prepared by", List.of("Telco Business Sales", "sales@example.com"));

                layout.heading("1. Product configuration");
                layout.paragraph(quote.productName(), 17, layout.bold, NAVY);
                if (quote.options().isEmpty()) {
                    layout.paragraph("No additional options selected", 10, layout.regular, MUTED);
                } else {
                    List<List<String>> options = quote.options().stream()
                        .map(option -> List.of(option.name(), option.value(), eur(option.price()))).toList();
                    layout.table(List.of("Feature", "Selected option", "Monthly surcharge"), options,
                        new float[] {WIDTH * 0.38f, WIDTH * 0.38f, WIDTH * 0.24f}, true);
                }

                long subtotal = quote.subtotal();
                long discount = quote.discount() == null ? 0 : quote.discount().appliedTo(subtotal);
                long monthly = subtotal - discount;
                var prices = new ArrayList<List<String>>();
                prices.add(List.of("Product base price", eur(quote.basePrice())));
                prices.add(List.of("Option surcharges", eur(subtotal - quote.basePrice())));
                prices.add(List.of("Monthly subtotal", eur(subtotal)));
                if (quote.discount() != null) {
                    prices.add(List.of(quote.discount().label(), "-" + eur(discount)));
                }
                layout.heading("2. Pricing summary");
                layout.table(List.of("Description", "Price"), prices,
                    new float[] {WIDTH * 0.75f, WIDTH * 0.25f}, true);
                layout.totals(monthly);

                layout.heading("3. Commercial terms");
                layout.table(List.of("Term", "Details"), List.of(
                    List.of("Contract duration", TERM_MONTHS + " months"),
                    List.of("Estimated activation time", "15 business days"),
                    List.of("Offer validity", "30 days from issue date"),
                    List.of("Prices", "All prices are exclusive of VAT")),
                    new float[] {WIDTH / 2, WIDTH / 2}, false);
                layout.y -= 8;
                layout.ensure(25 + 2 * LINE + 8 + 14);
                layout.twoColumns("Customer acceptance", List.of("Name: _____________________", "Signature: __________________"),
                    "For Telco Business", List.of("Alex Morgan", "Date: " + DATE.format(issued)));
                layout.y -= 8;
                layout.paragraph("Demo quotation. Customer and supplier details are fictional.", 9, layout.regular, MUTED);
            }
            document.save(bytes);
            return bytes.toByteArray();
        }
    }

    private static String eur(long cents) {
        return eur(BigDecimal.valueOf(cents, 2));
    }

    private static String eur(BigDecimal euros) {
        var amount = NumberFormat.getNumberInstance(Locale.ENGLISH);
        amount.setMinimumFractionDigits(2);
        amount.setMaximumFractionDigits(2);
        return "€ " + amount.format(euros);
    }

    private static final class Layout implements AutoCloseable {
        private final PDDocument document;
        private final PDType0Font regular;
        private final PDType0Font bold;
        private PDPageContentStream canvas;
        private float y;

        Layout(PDDocument document) throws IOException {
            this.document = document;
            regular = loadFont("NotoSans-Regular.ttf");
            bold = loadFont("NotoSans-Bold.ttf");
            newPage();
        }

        private PDType0Font loadFont(String filename) throws IOException {
            try (var font = QuotePdf.class.getResourceAsStream("/cpq/fonts/" + filename)) {
                if (font == null) {
                    throw new IOException("Missing PDF font " + filename);
                }
                return PDType0Font.load(document, font);
            }
        }

        private void newPage() throws IOException {
            close();
            var page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            canvas = new PDPageContentStream(document, page);
            y = TOP;
            text("TELCO BUSINESS", LEFT, y, 15, bold, BLUE);
            right("COMMERCIAL QUOTATION", LEFT + WIDTH, y, 9, bold, NAVY);
            fill(LEFT, y - 10, WIDTH, 1, PANEL);
            fill(LEFT, 43, WIDTH, 1, PANEL);
            text("TELCO BUSINESS  |  COMMERCIAL QUOTATION", LEFT, 30, 8, regular, MUTED);
            right("Page " + document.getNumberOfPages(), LEFT + WIDTH, 30, 8, regular, MUTED);
            y -= 25;
        }

        private void ensure(float height) throws IOException {
            if (y - height < BOTTOM) {
                newPage();
            }
        }

        private void heading(String label) throws IOException {
            ensure(70);
            y -= 12;
            paragraph(label, 12, bold, NAVY);
        }

        private void paragraph(String value, float size, PDType0Font font, Color color) throws IOException {
            for (String line : wrap(value, WIDTH, size, font)) {
                ensure(size + 5);
                text(line, LEFT, y - size, size, font, color);
                y -= size + 5;
            }
        }

        private void twoColumns(String leftTitle, List<String> leftLines, String rightTitle, List<String> rightLines)
            throws IOException {
            float height = 25 + LINE * Math.max(leftLines.size(), rightLines.size());
            ensure(height);
            fill(LEFT, y - height, WIDTH, height, PANEL);
            column(leftTitle, leftLines, LEFT + 11);
            column(rightTitle, rightLines, LEFT + WIDTH / 2 + 11);
            y -= height;
        }

        private void column(String title, List<String> lines, float x) throws IOException {
            text(title, x, y - 15, 10, bold, NAVY);
            float baseline = y - 15;
            for (String line : lines) {
                baseline -= LINE;
                text(line, x, baseline, 9, regular, NAVY);
            }
        }

        private void table(List<String> header, List<List<String>> rows, float[] widths, boolean rightLast)
            throws IOException {
            boolean headerPending = true;
            float pageCapacity = TOP - 25 - TABLE_HEADER - BOTTOM;
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                List<String> row = rows.get(rowIndex);
                var cells = new ArrayList<List<String>>(widths.length);
                for (int i = 0; i < widths.length; i++) {
                    cells.add(wrap(row.get(i), widths[i] - 20, TABLE_FONT, regular));
                }
                int lineCount = cells.stream().mapToInt(List::size).max().orElseThrow();
                float available = y - BOTTOM - (headerPending ? TABLE_HEADER : 0);
                float rowHeight = lineCount * LINE + 8;
                if (available < LINE + 8 || (rowHeight <= pageCapacity && rowHeight > available)) {
                    newPage();
                    headerPending = true;
                }
                if (headerPending) {
                    tableHeader(header, widths, rightLast);
                    headerPending = false;
                }
                for (int start = 0; start < lineCount;) {
                    int count = Math.min(lineCount - start, (int) ((y - BOTTOM - 8) / LINE));
                    float height = count * LINE + 8;
                    fill(LEFT, y - height, WIDTH, height, rowIndex % 2 == 0 ? STRIPE : Color.WHITE);
                    paintCells(cells, start, count, widths, rightLast, regular, NAVY);
                    y -= height;
                    start += count;
                    if (start < lineCount) {
                        newPage();
                        tableHeader(header, widths, rightLast);
                    }
                }
            }
        }

        private void tableHeader(List<String> header, float[] widths, boolean rightLast) throws IOException {
            fill(LEFT, y - TABLE_HEADER, WIDTH, TABLE_HEADER, NAVY);
            paintCells(header.stream().map(List::of).toList(), 0, 1, widths, rightLast, bold, Color.WHITE);
            y -= TABLE_HEADER;
        }

        private void paintCells(List<List<String>> cells, int first, int count, float[] widths, boolean rightLast,
                                PDType0Font font, Color color) throws IOException {
            float x = LEFT;
            for (int col = 0; col < widths.length; col++) {
                var lines = cells.get(col);
                for (int line = first; line < Math.min(first + count, lines.size()); line++) {
                    float baseline = y - 15 - (line - first) * LINE;
                    if (rightLast && col == widths.length - 1) {
                        right(lines.get(line), x + widths[col] - 10, baseline, TABLE_FONT, font, color);
                    } else {
                        text(lines.get(line), x + 10, baseline, TABLE_FONT, font, color);
                    }
                }
                x += widths[col];
            }
        }

        private void totals(long monthly) throws IOException {
            ensure(87);
            y -= 8;
            fill(LEFT, y - 77, WIDTH, 77, PANEL);
            text("FINAL MONTHLY FEE", LEFT + 10, y - 24, 10, bold, MUTED);
            right(eur(monthly), LEFT + WIDTH - 10, y - 28, 21, bold, GREEN);
            text("One-time activation", LEFT + 10, y - 48, 10, regular, NAVY);
            right(eur(0), LEFT + WIDTH - 10, y - 48, 10, regular, NAVY);
            text("Recurring total over " + TERM_MONTHS + " months", LEFT + 10, y - 65, 10, regular, NAVY);
            BigDecimal total = BigDecimal.valueOf(monthly, 2).multiply(BigDecimal.valueOf(TERM_MONTHS));
            right(eur(total), LEFT + WIDTH - 10, y - 65, 10, regular, NAVY);
            y -= 77;
        }

        private static List<String> wrap(String value, float maxWidth, float size, PDType0Font font) throws IOException {
            var lines = new ArrayList<String>();
            var line = new StringBuilder();
            for (String word : value.strip().split("(?U)\\s+")) {
                if (!line.isEmpty() && measure(font, line + " " + word, size) > maxWidth) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                if (!line.isEmpty()) {
                    line.append(' ');
                }
                for (int offset = 0; offset < word.length();) {
                    int codePoint = word.codePointAt(offset);
                    String character = Character.toString(codePoint);
                    if (!line.isEmpty() && measure(font, line + character, size) > maxWidth) {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                    line.appendCodePoint(codePoint);
                    offset += Character.charCount(codePoint);
                }
            }
            lines.add(line.toString());
            return lines;
        }

        private static float measure(PDType0Font font, String value, float size) throws IOException {
            return font.getStringWidth(value) * size / 1_000;
        }

        private void right(String value, float x, float baseline, float size, PDType0Font font, Color color)
            throws IOException {
            text(value, x - measure(font, value, size), baseline, size, font, color);
        }

        private void text(String value, float x, float baseline, float size, PDType0Font font, Color color)
            throws IOException {
            canvas.beginText();
            canvas.setFont(font, size);
            canvas.setNonStrokingColor(color);
            canvas.newLineAtOffset(x, baseline);
            canvas.showText(value);
            canvas.endText();
        }

        private void fill(float x, float bottom, float width, float height, Color color) throws IOException {
            canvas.setNonStrokingColor(color);
            canvas.addRect(x, bottom, width, height);
            canvas.fill();
        }

        @Override
        public void close() throws IOException {
            if (canvas != null) {
                canvas.close();
                canvas = null;
            }
        }
    }
}
