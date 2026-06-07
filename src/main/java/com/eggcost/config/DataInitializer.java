package com.eggcost.config;

import com.eggcost.entity.Farm;
import com.eggcost.entity.MonthlyCost;
import com.eggcost.entity.MonthlyProduction;
import com.eggcost.enums.CostStatus;
import com.eggcost.repository.FarmRepository;
import com.eggcost.repository.MonthlyCostRepository;
import com.eggcost.repository.MonthlyProductionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final FarmRepository farmRepository;
    private final MonthlyCostRepository monthlyCostRepository;
    private final MonthlyProductionRepository monthlyProductionRepository;

    private static final String[] FARM_NAMES = {
            "兴旺蛋鸡养殖场", "绿源生态养殖", "金丰牧业", "阳光禽业", "富民养殖专业合作社"
    };
    private static final String[] LOCATIONS = {
            "山东省德州市", "河北省石家庄市", "河南省安阳市", "江苏省南通市", "辽宁省朝阳市"
    };
    private static final int[] CHICKEN_COUNTS = {50000, 30000, 80000, 20000, 45000};

    private static final List<YearMonth> MONTHS = Arrays.asList(
            YearMonth.of(2024, 1), YearMonth.of(2024, 2), YearMonth.of(2024, 3),
            YearMonth.of(2024, 4), YearMonth.of(2024, 5), YearMonth.of(2024, 6),
            YearMonth.of(2024, 7), YearMonth.of(2024, 8), YearMonth.of(2024, 9),
            YearMonth.of(2024, 10), YearMonth.of(2024, 11), YearMonth.of(2024, 12),
            YearMonth.of(2025, 1), YearMonth.of(2025, 2), YearMonth.of(2025, 3),
            YearMonth.of(2025, 4), YearMonth.of(2025, 5), YearMonth.of(2025, 6)
    );

    private static final double[] EGG_PRICES = {
            4.20, 4.00, 3.75, 3.55, 3.40, 3.30,
            3.45, 3.85, 4.20, 4.50, 4.70, 4.80,
            4.90, 4.95, 4.85, 4.65, 4.55, 4.40
    };

    @Override
    public void run(String... args) {
        if (farmRepository.count() > 0) {
            log.info("数据已存在，跳过初始化");
            return;
        }

        log.info("开始初始化蛋鸡养殖成本利润数据...");
        Random random = new Random(42);

        Farm[] farms = new Farm[FARM_NAMES.length];
        for (int i = 0; i < FARM_NAMES.length; i++) {
            Farm farm = new Farm();
            farm.setName(FARM_NAMES[i]);
            farm.setLocation(LOCATIONS[i]);
            farm.setChickenCount(CHICKEN_COUNTS[i]);
            farm.setContactPerson("负责人" + (i + 1));
            farm.setContactPhone("138" + String.format("%08d", 10000000 + i));
            farm.setBreakEvenProfit(BigDecimal.ZERO);
            farms[i] = farmRepository.save(farm);
            log.info("创建养殖场: {}", farm.getName());
        }

        for (int farmIdx = 0; farmIdx < farms.length; farmIdx++) {
            Farm farm = farms[farmIdx];
            double costEfficiency;
            switch (farmIdx) {
                case 0:
                    costEfficiency = 1.08;
                    break;
                case 1:
                    costEfficiency = 1.18;
                    break;
                case 2:
                    costEfficiency = 0.90;
                    break;
                case 3:
                    costEfficiency = 0.95;
                    break;
                default:
                    costEfficiency = 1.00;
                    break;
            }

            for (int monthIdx = 0; monthIdx < MONTHS.size(); monthIdx++) {
                YearMonth month = MONTHS.get(monthIdx);
                int chickenCount = farm.getChickenCount();

                double baseFeedPerJin = 2.60 + random.nextDouble() * 0.25;
                double feedCostFactor = costEfficiency * (1 + Math.sin(monthIdx * 0.35) * 0.06);

                if (farmIdx == 1 && monthIdx >= 13) {
                    feedCostFactor *= 1.28;
                    baseFeedPerJin += 0.80;
                } else if (farmIdx == 0 && monthIdx >= 15) {
                    feedCostFactor *= 1.18;
                    baseFeedPerJin += 0.45;
                }

                double eggsPerChickenPerMonth = 22.5 + random.nextDouble() * 3.5;
                if (monthIdx >= 6 && monthIdx <= 8) {
                    eggsPerChickenPerMonth *= 0.92;
                }
                BigDecimal totalEggsJin = BigDecimal.valueOf(chickenCount * eggsPerChickenPerMonth / 2)
                        .setScale(2, RoundingMode.HALF_UP);

                BigDecimal feedCost = totalEggsJin.multiply(BigDecimal.valueOf(baseFeedPerJin * feedCostFactor))
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal laborCost = BigDecimal.valueOf(chickenCount * 2.2 * costEfficiency)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal vaccinationCost = BigDecimal.valueOf(chickenCount * 0.35 + random.nextDouble() * 800)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal depreciationCost = BigDecimal.valueOf(chickenCount * 0.85)
                        .setScale(2, RoundingMode.HALF_UP);
                BigDecimal otherCost = BigDecimal.valueOf(chickenCount * 0.55 + random.nextDouble() * 1500)
                        .setScale(2, RoundingMode.HALF_UP);

                MonthlyCost monthlyCost = new MonthlyCost();
                monthlyCost.setFarm(farm);
                monthlyCost.setCostMonth(month);
                monthlyCost.setFeedCost(feedCost);
                monthlyCost.setLaborCost(laborCost);
                monthlyCost.setVaccinationCost(vaccinationCost);
                monthlyCost.setDepreciationCost(depreciationCost);
                monthlyCost.setOtherCost(otherCost);

                if (monthIdx < MONTHS.size() - 1) {
                    monthlyCost.setStatus(CostStatus.MONTHLY_LOCKED);
                } else if (monthIdx == MONTHS.size() - 1) {
                    monthlyCost.setStatus(CostStatus.CONFIRMED);
                } else {
                    monthlyCost.setStatus(CostStatus.DRAFT);
                }
                monthlyCostRepository.save(monthlyCost);

                double priceVariation = (random.nextDouble() - 0.5) * 0.18;
                BigDecimal avgPrice = BigDecimal.valueOf(EGG_PRICES[monthIdx] + priceVariation)
                        .setScale(4, RoundingMode.HALF_UP);

                MonthlyProduction production = new MonthlyProduction();
                production.setFarm(farm);
                production.setProductionMonth(month);
                production.setEggProductionJin(totalEggsJin);
                production.setAvgPricePerJin(avgPrice);
                monthlyProductionRepository.save(production);

                BigDecimal totalCost = feedCost.add(laborCost).add(vaccinationCost)
                        .add(depreciationCost).add(otherCost);
                BigDecimal costPerJin = totalCost.divide(totalEggsJin, 4, RoundingMode.HALF_UP);
                BigDecimal profitPerJin = avgPrice.subtract(costPerJin);
                log.info("{} {} - 产蛋: {}斤, 单价: {}元/斤, 成本: {}元/斤, 单斤利润: {}元 {}",
                        farm.getName(), month, totalEggsJin, avgPrice, costPerJin, profitPerJin,
                        profitPerJin.compareTo(BigDecimal.ZERO) < 0 ? "【亏损】" : "");
            }
        }

        log.info("数据初始化完成，共创建 {} 个养殖场，{} 个月数据", farms.length, MONTHS.size());
    }
}
