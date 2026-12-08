package com.hcltech.demo.cpq.pricing;

import com.hp.ov.activator.ci.dde.inventory.service.ConnectionDBMgr;
import com.hp.ov.activator.mwfm.component.WFContext;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class QuotePricing {
    private QuotePricing() {
    }

    public static Map<String, String> calculateItemTotal(WFContext context, Connection connection, List<String> itemIds)
        throws SQLException {
        if (itemIds == null || itemIds.isEmpty()) {
            return uploadedTotal(0);
        }

        var db = new ConnectionDBMgr(connection, context);
        BigInteger total = BigInteger.ZERO;
        for (String itemId : itemIds) {
            var versions = db.findByServiceidAndShadow(itemId);
            var item = versions.v2 != null ? versions.v2 : versions.v1;
            if (item == null) {
                throw new IllegalStateException("Quote item not found: " + itemId);
            }

            Object price = item.getMetamap().get("price");
            if (price != null) {
                total = total.add(BigInteger.valueOf(Long.parseLong(price.toString())));
            }
        }
        return uploadedTotal(total.longValueExact());
    }

    private static Map<String, String> uploadedTotal(long total) {
        // DDE removes processed entries from uploaded_data.
        Map<String, String> uploadedData = new HashMap<>();
        uploadedData.put("totalitemcost", Long.toString(total));
        return uploadedData;
    }
}
