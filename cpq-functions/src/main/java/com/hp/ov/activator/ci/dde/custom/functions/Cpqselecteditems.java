package com.hp.ov.activator.ci.dde.custom.functions;

import com.hp.ov.activator.ci.dde.descriptor.functions.Utilities;
import com.hp.ov.activator.ci.dde.descriptor.service.Cardinality;
import com.hp.ov.activator.ci.dde.descriptor.service.DBMgr;
import com.hp.ov.activator.ci.dde.descriptor.service.DescFunction;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class Cpqselecteditems implements DescFunction {
    @Override
    public int getMinargs() {
        return 3;
    }

    @Override
    public int getMaxargs() {
        return 3;
    }

    @Override
    public Cardinality argCardinality() {
        return Cardinality.LIST;
    }

    @Override
    public Cardinality resultCardinality() {
        return Cardinality.LIST;
    }

    @Override
    public Object eval(DBMgr<?> db, Map<String, Object> metadata, List<Object> args) {
        var codes = new LinkedHashSet<>(Utilities.asStrList(args.get(0)));
        Map<String, Object> catalog = Utilities.asMap(args.get(1));
        Map<String, Object> options = Utilities.asMap(args.get(2));
        List<List<?>> selectedItems = new ArrayList<>();

        for (String code : codes) {
            Object catalogItem = catalog.get(code);
            if (catalogItem == null) {
                continue;
            }
            Map<String, Object> fields = Utilities.asMap(catalogItem);
            String id = Utilities.asStr(fields.get("id"));
            String name = Utilities.asStr(fields.get("name"));
            if (id != null && name != null) {
                // Keep the component key stable and escape slashes for DDE.
                String key = "i-" + Base64.getEncoder().encodeToString(id.getBytes(StandardCharsets.UTF_8))
                    .replace('/', '_');
                selectedItems.add(List.of(key, name, Utilities.asStrList(options.get(name)), id));
            }
        }
        return selectedItems;
    }
}
