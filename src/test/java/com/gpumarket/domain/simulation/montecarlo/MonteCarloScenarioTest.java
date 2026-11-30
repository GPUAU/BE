package com.gpumarket.domain.simulation.montecarlo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.gpumarket.domain.simulation.montecarlo.MonteCarloScenario.Assumptions;
import java.util.List;
import org.junit.jupiter.api.Test;

class MonteCarloScenarioTest {
  private static final double[] RETURNS = {0.03, -0.12, 0.02, 0.04, -0.01, 0.01};

  @Test
  void withoutVolatilityAPathStepsDownOnceAtItsDropMonth() {
    var paths =
        MonteCarloScenario.generate(
            assumptions(0, 0, 0, List.of(6.0, 6.0, 6.0), List.of(0.4, 0.4, 0.4)), RETURNS, 50, 7);

    for (var path : paths) {
      assertThat(path.dropMonth()).isEqualTo(6);
      assertThat(path.prices()[0]).isEqualTo(5.0);
      assertThat(path.prices()[6]).isEqualTo(5.0);
      assertThat(path.prices()[7]).isCloseTo(3.0, within(1e-9));
      assertThat(path.prices()[36]).isCloseTo(3.0, within(1e-9));
    }
  }

  @Test
  void noDropPathsKeepTheirRiseForTheWholeTerm() {
    var paths =
        MonteCarloScenario.generate(
            new Assumptions(
                5.0,
                36,
                List.of(6.0, 6.0, 6.0),
                List.of(0.4, 0.4, 0.4),
                1.0,
                List.of(0.2, 0.2, 0.2),
                1.0,
                0.0),
            RETURNS,
            20,
            3);

    for (var path : paths) {
      assertThat(path.dropMonth()).isNull();
      assertThat(path.riseSize()).isEqualTo(0.2);
      assertThat(path.prices()[1]).isCloseTo(5.0 * (1 + 0.2 / 3), within(1e-4));
      assertThat(path.prices()[3]).isCloseTo(6.0, within(1e-9));
      assertThat(path.prices()[36]).isCloseTo(6.0, within(1e-9));
    }
  }

  @Test
  void dropProbabilityAndDetrendedNoiseBehaveAsConfigured() {
    var paths =
        MonteCarloScenario.generate(
            assumptions(0, 0.25, 0.5, List.of(2.0, 6.0, 18.0), List.of(0.35, 0.42, 0.49)),
            RETURNS,
            4000,
            11);

    double noDropShare = paths.stream().filter(path -> path.dropMonth() == null).count() / 4000.0;
    assertThat(noDropShare).isCloseTo(0.25, within(0.03));
    assertThat(paths)
        .filteredOn(path -> path.dropMonth() != null)
        .allSatisfy(
            path -> {
              assertThat(path.dropMonth()).isBetween(2, 18);
              assertThat(path.dropSize()).isBetween(0.35, 0.49);
            });
    double meanLogLevel =
        paths.stream()
            .filter(path -> path.dropMonth() == null)
            .mapToDouble(path -> Math.log(path.prices()[36] / 5.0))
            .average()
            .orElseThrow();
    assertThat(meanLogLevel).isCloseTo(0, within(0.05));
  }

  @Test
  void sameSeedReproducesTheSamePaths() {
    var first =
        MonteCarloScenario.generate(
            assumptions(0.5, 0.15, 0.5, List.of(2.0, 6.0, 18.0), List.of(0.35, 0.42, 0.49)),
            RETURNS,
            100,
            99);
    var second =
        MonteCarloScenario.generate(
            assumptions(0.5, 0.15, 0.5, List.of(2.0, 6.0, 18.0), List.of(0.35, 0.42, 0.49)),
            RETURNS,
            100,
            99);

    assertThat(first.get(42).prices()).containsExactly(second.get(42).prices());
  }

  private static Assumptions assumptions(
      double riseProbability,
      double noDropProbability,
      double volatility,
      List<Double> dropMonth,
      List<Double> dropSize) {
    return new Assumptions(
        5.0,
        36,
        dropMonth,
        dropSize,
        riseProbability,
        List.of(0.05, 0.12, 0.25),
        noDropProbability,
        volatility);
  }
}
