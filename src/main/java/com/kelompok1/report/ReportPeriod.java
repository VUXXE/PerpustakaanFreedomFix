package com.kelompok1.report;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

/**
 * Represents a report duration filter (All Time, Per Day, Per Month, or Per Year)
 * and supplies consistent JasperReports parameters, display labels, and filenames.
 */
public final class ReportPeriod {

    public enum Type {
        ALL("Semua Waktu"),
        DAY("Per Hari"),
        MONTH("Per Bulan"),
        YEAR("Per Tahun");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static final String[] MONTH_NAMES = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private final Type type;
    private final LocalDate date;
    private final int month;
    private final int year;

    private ReportPeriod(Type type, LocalDate date, int month, int year) {
        this.type = Objects.requireNonNull(type, "type");
        LocalDate safeDate = date != null ? date : LocalDate.now();
        this.date = safeDate;
        this.month = (month >= 1 && month <= 12) ? month : safeDate.getMonthValue();
        this.year = year > 0 ? year : safeDate.getYear();
    }

    public static ReportPeriod all() {
        LocalDate now = LocalDate.now();
        return new ReportPeriod(Type.ALL, now, now.getMonthValue(), now.getYear());
    }

    public static ReportPeriod forDay(LocalDate date) {
        LocalDate target = date != null ? date : LocalDate.now();
        return new ReportPeriod(Type.DAY, target, target.getMonthValue(), target.getYear());
    }

    public static ReportPeriod forMonth(int month, int year) {
        int safeMonth = Math.max(1, Math.min(12, month));
        int safeYear = year > 0 ? year : LocalDate.now().getYear();
        LocalDate firstOfMonth = LocalDate.of(safeYear, safeMonth, 1);
        return new ReportPeriod(Type.MONTH, firstOfMonth, safeMonth, safeYear);
    }

    public static ReportPeriod forYear(int year) {
        int safeYear = year > 0 ? year : LocalDate.now().getYear();
        LocalDate firstOfYear = LocalDate.of(safeYear, 1, 1);
        return new ReportPeriod(Type.YEAR, firstOfYear, 1, safeYear);
    }

    public static ReportPeriod fromParameters(Map<String, Object> parameters) {
        LocalDate now = LocalDate.now();
        if (parameters == null) {
            return forMonth(now.getMonthValue(), now.getYear());
        }
        String rawType = parameters.get("period_type") != null
                ? parameters.get("period_type").toString().trim().toUpperCase()
                : "MONTH";
        int month = parameters.get("report_month") instanceof Number
                ? ((Number) parameters.get("report_month")).intValue()
                : now.getMonthValue();
        int year = parameters.get("report_year") instanceof Number
                ? ((Number) parameters.get("report_year")).intValue()
                : now.getYear();
        LocalDate parsedDate = now;
        if (parameters.get("report_date") != null) {
            try {
                parsedDate = LocalDate.parse(parameters.get("report_date").toString().trim());
            } catch (Exception ignored) {}
        }

        return switch (rawType) {
            case "ALL" -> all();
            case "DAY" -> forDay(parsedDate);
            case "YEAR" -> forYear(year);
            default -> forMonth(month, year);
        };
    }

    public Type getType() {
        return type;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getMonth() {
        return month;
    }

    public int getYear() {
        return year;
    }

    public String getDisplayLabel() {
        return switch (type) {
            case ALL -> "Semua Waktu";
            case DAY -> String.format("%02d %s %d", date.getDayOfMonth(), MONTH_NAMES[date.getMonthValue() - 1], date.getYear());
            case MONTH -> MONTH_NAMES[month - 1] + " " + year;
            case YEAR -> "Tahun " + year;
        };
    }

    public String getFileSuffix() {
        return switch (type) {
            case ALL -> "semua";
            case DAY -> date.toString().replace('-', '_');
            case MONTH -> String.format("%04d_%02d", year, month);
            case YEAR -> String.format("%04d", year);
        };
    }

    public String buildPdfFileName(String baseName) {
        return baseName + "_" + getFileSuffix() + ".pdf";
    }

    public void applyParameters(Map<String, Object> params) {
        params.put("period_type", type.name());
        params.put("report_date", date.toString());
        params.put("report_month", month);
        params.put("report_year", year);
        String label = getDisplayLabel();
        params.put("period_label", label);
        params.put("month_label", label);
    }
}
