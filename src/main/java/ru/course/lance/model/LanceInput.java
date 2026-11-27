package ru.course.lance.model;

public record LanceInput(
        double qTotalNm3Min,
        double p0Pa,
        double p1Pa,
        double t0K,
        double mu,
        int nNozzles,
        double angleDeg,
        double dInletMm
) {}