package com.hcltech.demo.cpq.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuotePdfTest {
    private static final LocalDate ISSUED = LocalDate.of(2026, 12, 2);

    @Test
    void rendersTheDemoQuoteWithTheCatalogPricesAndFixedPromotion() throws Exception {
        var quote = new QuotePdfData("PDF-DEMO", "Business Internet", 5_000, List.of(
            new QuotePdfData.Option("Technology", "FTTH", 0),
            new QuotePdfData.Option("Bandwidth", "1G", 3_000),
            new QuotePdfData.Option("Service level", "SILVER", 2_000)),
            new QuotePdfData.Discount("Promotional discount", QuotePdfData.DiscountType.FIXED, 2_000));

        String pdfText;
        try (var pdf = Loader.loadPDF(QuotePdf.render(quote, ISSUED))) {
            assertEquals(1, pdf.getNumberOfPages());
            pdfText = new PDFTextStripper().getText(pdf);
        }
        assertTrue(pdfText.contains("Business Internet"));
        assertTrue(pdfText.contains("Technology FTTH € 0.00"));
        assertTrue(pdfText.contains("Bandwidth 1G € 30.00"));
        assertTrue(pdfText.contains("Service level SILVER € 20.00"));
        assertTrue(pdfText.contains("Product base price € 50.00"));
        assertTrue(pdfText.contains("Promotional discount -€ 20.00"));
        assertTrue(pdfText.contains("FINAL MONTHLY FEE € 80.00"));
        assertTrue(pdfText.contains("Recurring total over 24 months € 1,920.00"));
        assertTrue(pdfText.contains("Customer and supplier details are fictional."));
    }

    @Test
    void roundsPercentageDiscountsToTheNearestCent() throws Exception {
        var quote = new QuotePdfData("PDF-PERCENT", "Réseau Pro", 101, List.of(),
            new QuotePdfData.Discount("New customer discount", QuotePdfData.DiscountType.PERCENTAGE, 5_000));

        String pdfText = pdfText(quote);
        assertTrue(pdfText.contains("Réseau Pro"));
        assertTrue(pdfText.contains("New customer discount (50%) -€ 0.51"));
        assertTrue(pdfText.contains("FINAL MONTHLY FEE € 0.50"));
    }

    @Test
    void paginatesLongOptionListsAndChargesTheSubtotalWithoutADiscount() throws Exception {
        var options = IntStream.rangeClosed(1, 70)
            .mapToObj(index -> new QuotePdfData.Option("Feature " + index, "Long option ".repeat(8), 100)).toList();
        var quote = new QuotePdfData("PDF-MULTIPAGE", "Business Internet", 5_000, options, null);

        try (var pdf = Loader.loadPDF(QuotePdf.render(quote, ISSUED))) {
            assertTrue(pdf.getNumberOfPages() > 2);
            String text = new PDFTextStripper().getText(pdf);
            assertTrue(text.contains("Feature 70"));
            assertTrue(text.contains("FINAL MONTHLY FEE € 120.00"));
            assertTrue(text.contains("Page " + pdf.getNumberOfPages()));
            assertFalse(text.toLowerCase().contains("discount"));
        }
    }

    private static String pdfText(QuotePdfData quote) throws Exception {
        try (var pdf = Loader.loadPDF(QuotePdf.render(quote, ISSUED))) {
            return new PDFTextStripper().getText(pdf);
        }
    }
}
