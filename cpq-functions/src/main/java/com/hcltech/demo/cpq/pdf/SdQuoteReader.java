package com.hcltech.demo.cpq.pdf;

import com.hp.ov.activator.ci.dde.descriptor.service.ServiceInst;
import com.hp.ov.activator.ci.dde.inventory.Service;
import com.hp.ov.activator.ci.dde.inventory.service.ConnectionDBMgr;
import com.hp.ov.activator.mwfm.component.WFContext;
import com.hp.ov.activator.mwfm.component.WFException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class SdQuoteReader {
    private static final String QUOTE_TYPE = "CPQ::Quote::Quote";
    private static final String ITEM_TYPE = "CPQ::Quote::Item";
    private static final String DISCOUNT_TYPE = "CPQ::Quote::Discount";

    private SdQuoteReader() {
    }

    public static Service findQuote(WFContext context, Connection connection, String serviceId)
        throws SQLException, WFException {
        var db = new ConnectionDBMgr(connection, context);
        var quote = db.findByServiceidNarrow(ServiceInst.removeShadowRef(serviceId));
        if (quote == null || !QUOTE_TYPE.equals(quote.getServicetype()) || quote.getIs_shadow()) {
            throw new WFException("The committed CPQ Quote was not found");
        }
        return quote;
    }

    static QuotePdfData read(Service quote, Connection connection) throws SQLException {
        if (!QUOTE_TYPE.equals(quote.getServicetype()) || quote.getIs_shadow()) {
            throw new IllegalArgumentException("Expected a committed CPQ Quote");
        }
        var product = quote.getMetamap();
        String productName = requiredText(product, "productname");
        long basePrice = nonNegativeInteger(product, "baseprice");
        var options = new ArrayList<QuotePdfData.Option>();
        QuotePdfData.Discount discount = null;

        for (var child : quote.getChildren(connection).values()) {
            if (child.getIs_shadow()) {
                continue;
            }
            switch (child.getServicetype()) {
                case ITEM_TYPE -> {
                    var item = child.getMetamap();
                    if (item.get("selectedvalue") instanceof String selected && !selected.isBlank()) {
                        options.add(new QuotePdfData.Option(requiredText(item, "name"), selected,
                            nonNegativeInteger(item, "price")));
                    }
                }
                case DISCOUNT_TYPE -> {
                    if (discount != null) {
                        throw new IllegalArgumentException("The Quote contains multiple discount components");
                    }
                    var details = child.getMetamap();
                    var type = QuotePdfData.DiscountType.valueOf(requiredText(details, "discounttype"));
                    long value = nonNegativeInteger(details, "discountvalue");
                    if (type == QuotePdfData.DiscountType.PERCENTAGE && value > 10_000) {
                        throw new IllegalArgumentException("The percentage discount exceeds 100%");
                    }
                    discount = new QuotePdfData.Discount(requiredText(details, "name"), type, value);
                }
                default -> { }
            }
        }
        options.sort(Comparator.comparing(QuotePdfData.Option::name).thenComparing(QuotePdfData.Option::value));
        return new QuotePdfData(quote.getServicename(), productName, basePrice, List.copyOf(options), discount);
    }

    private static String requiredText(Map<String, Object> data, String name) {
        if (data.get(name) instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new IllegalArgumentException("Missing Quote value: " + name);
    }

    private static long nonNegativeInteger(Map<String, Object> data, String name) {
        Object value = data.get(name);
        if (value != null) {
            try {
                long number = Long.parseLong(value.toString());
                if (number >= 0) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // Use the same error for missing, negative and non-integer amounts.
            }
        }
        throw new IllegalArgumentException("Expected a non-negative Quote amount for " + name);
    }
}
