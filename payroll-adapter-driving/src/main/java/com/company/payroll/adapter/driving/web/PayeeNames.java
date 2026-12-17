package com.company.payroll.adapter.driving.web;

import com.company.payroll.application.party.PayeeResponse;
import com.company.payroll.application.scheme.query.SchemeAdminQueryService;

import java.util.LinkedHashMap;
import java.util.Map;

final class PayeeNames {

    private PayeeNames() {
    }

    static Map<String, String> of(SchemeAdminQueryService admin) {
        Map<String, String> names = new LinkedHashMap<>();
        admin.payees().forEach(p -> names.put(p.id(), p.name()));
        return names;
    }
}
