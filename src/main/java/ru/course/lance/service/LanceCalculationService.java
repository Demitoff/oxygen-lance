package ru.course.lance.service;

import ru.course.lance.model.LanceInput;
import ru.course.lance.model.LavalResult;

public class LanceCalculationService {
    private static final double K = 1.4;
    private static final double R = 259.8;
    private static final double RHO_N = 1.429;

    public LavalResult calculate(LanceInput in) {
        validate(in);

        double gTotal = in.qTotalNm3Min() * RHO_N / 60.0;
        double g1 = gTotal / in.nNozzles();

        double beta = in.p1Pa() / in.p0Pa();
        double betaKr = Math.pow(2.0 / (K + 1.0), K / (K - 1.0));
        boolean critical = beta <= betaKr;

        double coeff = Math.pow(2.0 / (K + 1.0), (K + 1.0) / (2.0 * (K - 1.0)));
        double aKr = g1 / (in.mu() * in.p0Pa() / Math.sqrt(in.t0K())
                * Math.sqrt(K / R) * coeff);
        double dKrM = Math.sqrt(4.0 * aKr / Math.PI);

        double me = Math.sqrt(2.0 / (K - 1.0)
                * (Math.pow(in.p0Pa() / in.p1Pa(), (K - 1.0) / K) - 1.0));

        double areaRatio = (1.0 / me) * Math.pow(
                (2.0 / (K + 1.0)) * (1.0 + (K - 1.0) / 2.0 * me * me),
                (K + 1.0) / (2.0 * (K - 1.0)));

        double dExitM = dKrM * Math.sqrt(areaRatio);

        double theta = Math.toRadians(12.0);
        double betaConv = Math.toRadians(40.0);
        double lDivM = (dExitM - dKrM) / (2.0 * Math.tan(theta / 2.0));
        double lConvM = (in.dInletMm() / 1000.0 - dKrM)
                / (2.0 * Math.tan(betaConv / 2.0));

        return new LavalResult(betaKr, critical, gTotal, g1,
                dKrM * 1000.0, me, dExitM * 1000.0,
                lDivM * 1000.0, lConvM * 1000.0);
    }

    private void validate(LanceInput in) {
        if (in.qTotalNm3Min() <= 0) throw new IllegalArgumentException("Q <= 0");
        if (in.p0Pa() <= in.p1Pa()) throw new IllegalArgumentException("P0 <= P1");
        if (in.t0K() <= 0) throw new IllegalArgumentException("T <= 0");
        if (in.mu() <= 0 || in.mu() > 1) throw new IllegalArgumentException("mu");
        if (in.nNozzles() < 1) throw new IllegalArgumentException("n < 1");
    }
}