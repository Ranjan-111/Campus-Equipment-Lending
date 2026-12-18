package edu.sst.campusequipmentlending.service;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

final class FieldValues {
    private FieldValues() {}

    static Set<String> tags(Set<String> tags) {
        return tags.stream().map(String::strip).map(tag -> tag.toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    static String email(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
