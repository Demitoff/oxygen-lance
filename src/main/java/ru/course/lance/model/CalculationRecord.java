package ru.course.lance.model;

import java.time.LocalDateTime;

public record CalculationRecord(long id, long userId, LocalDateTime createdAt,
                                LanceInput input, LavalResult result) {

    public String[] toCsvRow() {
        return new String[]{
                String.valueOf(id),
                String.valueOf(userId),
                createdAt.toString(),
                String.valueOf(input.qTotalNm3Min()),
                String.valueOf(input.p0Pa()),
                String.valueOf(input.p1Pa()),
                String.valueOf(input.t0K()),
                String.valueOf(input.mu()),
                String.valueOf(input.nNozzles()),
                String.valueOf(input.angleDeg()),
                String.valueOf(result.dKrMm()),
                String.valueOf(result.dExitMm()),
                String.valueOf(result.lDivMm()),
                String.valueOf(result.lConvMm())
        };
    }

    public static CalculationRecord fromCsvRow(String[] r) {
        LanceInput in = new LanceInput(
                Double.parseDouble(r[3]), Double.parseDouble(r[4]),
                Double.parseDouble(r[5]), Double.parseDouble(r[6]),
                Double.parseDouble(r[7]), Integer.parseInt(r[8]),
                Double.parseDouble(r[9]), 50);
        LavalResult res = new LavalResult(0.528, true, 0, 0,
                Double.parseDouble(r[10]), 0,
                Double.parseDouble(r[11]),
                Double.parseDouble(r[12]),
                Double.parseDouble(r[13]));
        return new CalculationRecord(Long.parseLong(r[0]), Long.parseLong(r[1]),
                LocalDateTime.parse(r[2]), in, res);
    }
}