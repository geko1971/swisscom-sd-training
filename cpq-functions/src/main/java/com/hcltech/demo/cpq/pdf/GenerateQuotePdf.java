package com.hcltech.demo.cpq.pdf;

import com.hp.ov.activator.ci.dde.inventory.Service;
import com.hp.ov.activator.mwfm.component.WFConfigException;
import com.hp.ov.activator.mwfm.component.WFException;
import com.hp.ov.activator.mwfm.component.WFProcessNode;
import com.hp.ov.activator.mwfm.engine.module.DatabaseModule;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Map;

public final class GenerateQuotePdf extends WFProcessNode {
    private static final String QUOTE = "quote";
    private static final String PDF_BASE64 = "pdfBase64";

    @Override
    public void init(Map<String, String> config) throws WFConfigException {
        super.init(config);
        for (String parameter : List.of(QUOTE, PDF_BASE64)) {
            String binding = config.get(parameter);
            if (binding == null || binding.isBlank() || binding.startsWith("constant:")) {
                throw new WFConfigException("Bind " + parameter + " to a case-packet variable");
            }
        }
    }

    @Override
    public void nodeEntered() throws WFException {
        if (!(getVariableOrConstant(QUOTE) instanceof Service quote)) {
            throw new WFException("Expected an SD inventory Quote in parameter " + QUOTE);
        }
        try {
            QuotePdfData data = readQuote(quote);
            byte[] pdf = QuotePdf.render(data, LocalDate.now(ZoneOffset.UTC));
            setValue(PDF_BASE64, Base64.getEncoder().encodeToString(pdf));
        } catch (IOException | SQLException | IllegalArgumentException | ArithmeticException failure) {
            throw new WFException("Cannot generate the Quote PDF: " + failure.getMessage(), failure);
        }
    }

    private QuotePdfData readQuote(Service quote) throws SQLException, WFException {
        if (!(getContext().getModule("db") instanceof DatabaseModule db)) {
            throw new WFException("The SD database module is unavailable");
        }
        var connection = db.getConnection();
        if (connection == null) {
            throw new WFException("Cannot open an SD inventory connection");
        }
        try {
            return SdQuoteReader.read(quote, connection);
        } finally {
            db.releaseConnection(connection);
        }
    }
}
