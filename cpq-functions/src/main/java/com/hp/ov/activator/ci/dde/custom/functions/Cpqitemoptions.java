package com.hp.ov.activator.ci.dde.custom.functions;

import com.hp.ov.activator.ci.dde.descriptor.functions.Utilities;
import com.hp.ov.activator.ci.dde.descriptor.service.Cardinality;
import com.hp.ov.activator.ci.dde.descriptor.service.DBMgr;
import com.hp.ov.activator.ci.dde.descriptor.service.DescFunction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Cpqitemoptions implements DescFunction {
    @Override
    public int getMinargs() {
        return 1;
    }

    @Override
    public int getMaxargs() {
        return 1;
    }

    @Override
    public Cardinality argCardinality() {
        return Cardinality.LIST;
    }

    @Override
    public Cardinality resultCardinality() {
        return Cardinality.SCALAR;
    }

    @Override
    public Object eval(DBMgr<?> db, Map<String, Object> metadata, List<Object> args) {
        List<List<?>> options = new ArrayList<>();
        for (Object item : Utilities.asList(args.get(0))) {
            Map<String, Object> fields = Utilities.asMap(item);
            String name = Utilities.asStr(fields.get("name"));
            if (name != null) {
                options.add(List.of(name, Utilities.asStrList(fields.get("allowedvalues"))));
            }
        }
        return options;
    }
}
