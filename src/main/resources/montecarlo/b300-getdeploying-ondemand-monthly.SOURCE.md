# b300-getdeploying-ondemand-monthly.csv 출처

- 원자료: GetDeploying, GPU rental price history (`https://getdeploying.com/dataset/gpu-prices/nvidia-b300.csv`), CC BY 4.0
  - 표기: "GetDeploying, GPU rental price history, https://getdeploying.com/gpus, CC BY 4.0"
- 사용한 열: `billing_type = ON_DEMAND` 행의 `provider_median_price` (사업자마다 한 표씩 센 주간 중앙값, USD/GPU·시간)
- 기간: 2025-12-01 주 ~ 2026-11-30 주 (53주), 조회일 2026-12-01
- 가공: 같은 달에 속한 주간 값의 중앙값을 그 달 값으로 사용 (월 = 주의 시작 월요일 기준)
- 용도: 장기계약 시나리오(`/api/v1/contract-price-scenarios`)의 월별 등락 폭. 월별 로그 변화율에서 평균(추세)을 빼고 재추출하므로 가격 수준이나 상승 추세는 결과에 들어가지 않는다.
- 주의: 사업자 수가 2곳(2025-12)에서 19곳(2026-11)으로 늘어 초기 월은 표본이 작다.
