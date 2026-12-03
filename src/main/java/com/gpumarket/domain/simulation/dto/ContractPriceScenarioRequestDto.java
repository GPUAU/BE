package com.gpumarket.domain.simulation.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.gpumarket.domain.simulation.dto.CostSimulationRequestDto.ExactInteger;
import com.gpumarket.domain.simulation.montecarlo.MonteCarloJson.ExactNumber;
import com.gpumarket.domain.simulation.montecarlo.MonteCarloJson.StrictFields;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 장기 계약 기간의 시장 단가 시나리오 경로 요청.
 *
 * <p>model을 주면 그 모델의 공개 온디맨드 가격 이력으로 월별 등락 폭을 만든다(없으면 B300).
 *
 * <p>경로마다 신모델 공급에 따른 계단식 인하 시점·폭, 인하 전 선상승, 계약 기간 내 인하 없음을 뽑고 과거 월별 변화율(추세 제거)로 등락을 더한다. 집계는 화면에서
 * 경로를 묶어(청크) 받아 진행 상황과 함께 계산한다.
 */
public record ContractPriceScenarioRequestDto(
    @JsonDeserialize(using = ExactNumber.class) @NotNull Double basePrice,
    @JsonDeserialize(using = ExactInteger.class) @NotNull @Min(12) @Max(60) Integer termMonths,
    @JsonDeserialize(using = ExactInteger.class) @NotNull @Min(100) @Max(5000) Integer nPaths,
    @JsonDeserialize(using = ExactInteger.class) @NotNull @Min(0) Integer seed,
    @JsonDeserialize(contentUsing = ExactNumber.class) @NotNull @Size(min = 3, max = 3)
        List<@NotNull Double> dropMonthTri,
    @JsonDeserialize(contentUsing = ExactNumber.class) @NotNull @Size(min = 3, max = 3)
        List<@NotNull Double> dropSizeTri,
    @JsonDeserialize(using = ExactNumber.class) @NotNull Double riseProbability,
    @JsonDeserialize(contentUsing = ExactNumber.class) @NotNull @Size(min = 3, max = 3)
        List<@NotNull Double> riseSizeTri,
    @JsonDeserialize(using = ExactNumber.class) @NotNull Double noDropProbability,
    @JsonDeserialize(using = ExactNumber.class) @NotNull Double volatilityScale,
    // 월별 등락 폭에 쓸 공개 가격 이력의 GPU 모델(H100·B200·B300). 비우면 B300
    String model)
    implements StrictFields {}
