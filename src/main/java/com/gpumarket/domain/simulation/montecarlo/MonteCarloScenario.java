package com.gpumarket.domain.simulation.montecarlo;

import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

/**
 * 신모델 공급에 따른 구모델 장기 예약가의 계단식 인하 시나리오.
 *
 * <p>경로마다 (1) 계약 기간 안에 인하가 없는지, (2) 인하 전에 먼저 오르는지와 상승 폭, (3) 인하 시점과 폭을 뽑는다. 인하 전 상승은 처음 3개월에 걸쳐 오르고
 * 인하 시점까지 유지되며, 인하 뒤 가격은 기준가 대비 하락 폭만큼 내려간 수준에서 유지된다. 그 위에 과거 월별 변화율(평균 제거)을 블록 재추출한 등락을
 * volatilityScale 배로 곱한다.
 */
public final class MonteCarloScenario {
  static final int RISE_RAMP_MONTHS = 3;
  private static final long SCENARIO_STREAM_SALT = 0x5C3A_91D7_2E4B_6F08L;

  private MonteCarloScenario() {}

  public record Assumptions(
      double basePrice,
      int termMonths,
      List<Double> dropMonthTri,
      List<Double> dropSizeTri,
      double riseProbability,
      List<Double> riseSizeTri,
      double noDropProbability,
      double volatilityScale) {}

  /** dropMonth가 null이면 계약 기간 안에 인하가 없는 경로다. */
  public record ScenarioPath(
      double[] prices, Integer dropMonth, double dropSize, double riseSize) {}

  public static List<ScenarioPath> generate(
      Assumptions assumptions, double[] historyReturns, int nPaths, int seed) {
    int months = assumptions.termMonths();
    double mean = Arrays.stream(historyReturns).average().orElseThrow();
    double[] detrended = Arrays.stream(historyReturns).map(value -> value - mean).toArray();
    double[][] noise =
        MonteCarloMarket.generatePaths(
            new MonteCarloConfig.Simulation(nPaths, seed, 3.0, 0.0, List.of(0.0, 0.0, 0.0)),
            months,
            MonteCarloConfig.Post12Trend.KEEP,
            detrended);

    var random = new SplittableRandom(seed ^ SCENARIO_STREAM_SALT);
    ScenarioPath[] paths = new ScenarioPath[nPaths];
    for (int i = 0; i < nPaths; i++) {
      boolean noDrop = random.nextDouble() < assumptions.noDropProbability();
      double rise =
          random.nextDouble() < assumptions.riseProbability()
              ? draw(assumptions.riseSizeTri(), random)
              : 0;
      int dropMonth = (int) Math.round(draw(assumptions.dropMonthTri(), random));
      double dropSize = draw(assumptions.dropSizeTri(), random);
      Integer effectiveDrop = noDrop || dropMonth >= months ? null : dropMonth;

      double[] prices = new double[months + 1];
      prices[0] = assumptions.basePrice();
      for (int month = 1; month <= months; month++) {
        double level =
            effectiveDrop != null && month > effectiveDrop
                ? 1 - dropSize
                : 1 + rise * Math.min(1.0, (double) month / RISE_RAMP_MONTHS);
        double wiggle = Math.exp(assumptions.volatilityScale() * Math.log(noise[i][month]));
        prices[month] = round4(assumptions.basePrice() * level * wiggle);
      }
      paths[i] = new ScenarioPath(prices, effectiveDrop, round4(dropSize), round4(rise));
    }
    return List.of(paths);
  }

  private static double draw(List<Double> tri, SplittableRandom random) {
    return MonteCarloMarket.triangular(tri.get(0), tri.get(1), tri.get(2), random);
  }

  private static double round4(double value) {
    return Math.round(value * 10_000) / 10_000.0;
  }
}
