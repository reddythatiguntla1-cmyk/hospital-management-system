package com.hospital.hospital_management_sysytem.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;

import java.util.Locale;

final class SearchUtil {
    private SearchUtil() {
    }

    static String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    /** Case-insensitive "contains" predicate across several expressions; user input is escaped and bound as a parameter. */
    @SafeVarargs
    static Predicate containsAny(CriteriaBuilder cb, String q, Expression<String>... exprs) {
        String pattern = "%" + q.toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        Predicate[] ps = new Predicate[exprs.length];
        for (int i = 0; i < exprs.length; i++) {
            ps[i] = cb.like(cb.lower(exprs[i]), pattern, '\\');
        }
        return cb.or(ps);
    }
}
