package com.hcltech.demo.cpq.pdf;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

record QuotePdfData(String reference, String productName, long basePrice, List<Option> options, Discount discount) {
    long subtotal() {
        long subtotal = basePrice;
        for (Option option : options) {
            subtotal = Math.addExact(subtotal, option.price());
        }
        return subtotal;
    }

    record Option(String name, String value, long price) {
    }

    record Discount(String name, DiscountType type, long value) {
        long appliedTo(long subtotal) {
            if (type == DiscountType.FIXED) {
                return Math.min(value, subtotal);
            }
            return BigDecimal.valueOf(subtotal).multiply(BigDecimal.valueOf(value, 4))
                .setScale(0, RoundingMode.HALF_UP).longValueExact();
        }

        String label() {
            return type == DiscountType.FIXED ? name
                : name + " (" + BigDecimal.valueOf(value, 2).stripTrailingZeros().toPlainString() + "%)";
        }
    }

    enum DiscountType { FIXED, PERCENTAGE }
}
