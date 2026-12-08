package ua.kpi.comsys.vthreads;

import java.time.LocalDate;

public record SearchQuery(String origin,
                          String destination,
                          LocalDate date) {


    static void validate(SearchQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("Запит є обов'язковим");
        }

        if (query.origin() == null || !query.origin().matches("[A-Z]{3}")
                || query.destination() == null || !query.destination().matches("[A-Z]{3}")) {
            throw new IllegalArgumentException("Код аеропорту має містити три великі латинські літери");
        }

        if (query.origin().equals(query.destination())) {
            throw new IllegalArgumentException("Аеропорти вильоту та призначення мають відрізнятися");
        }

        LocalDate today = LocalDate.now();
        if (query.date() == null || !query.date().isAfter(today)
                || query.date().isAfter(today.plusYears(1))) {
            throw new IllegalArgumentException("Дата має бути в майбутньому в межах одного року");
        }
    }


}
