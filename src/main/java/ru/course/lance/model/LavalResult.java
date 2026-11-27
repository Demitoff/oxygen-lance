package ru.course.lance.model;

public record LavalResult(
        double betaKr,
        boolean criticalMode,
        double gTotalKgS,
        double gPerNozzleKgS,
        double dKrMm,
        double machExit,
        double dExitMm,
        double lDivMm,
        double lConvMm
) {}