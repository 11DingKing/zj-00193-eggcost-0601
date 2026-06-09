package com.eggcost;

import com.eggcost.dto.LossWarningDTO;
import com.eggcost.dto.MonthlyCostRequest;
import com.eggcost.dto.MonthlyProductionRequest;
import com.eggcost.dto.MonthlyProfitDTO;
import com.eggcost.entity.Farm;
import com.eggcost.entity.MonthlyCost;
import com.eggcost.entity.MonthlyProduction;
import com.eggcost.enums.CostStatus;
import com.eggcost.repository.FarmRepository;
import com.eggcost.repository.MonthlyCostRepository;
import com.eggcost.repository.MonthlyProductionRepository;
import com.eggcost.service.CostService;
import com.eggcost.service.ProfitService;
import com.eggcost.service.ProductionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.yml")
@Transactional
class CostProfitIntegrationTest {

    @Autowired
    private FarmRepository farmRepository;

    @Autowired
    private MonthlyCostRepository monthlyCostRepository;

    @Autowired
    private MonthlyProductionRepository monthlyProductionRepository;

    @Autowired
    private CostService costService;

    @Autowired
    private ProductionService productionService;

    @Autowired
    private ProfitService profitService;

    private Farm testFarm;
    private static final YearMonth TEST_MONTH = YearMonth.of(2025, 1);

    @BeforeEach
    void setUp() {
        testFarm = new Farm();
        testFarm.setName("测试养殖场");
        testFarm.setLocation("测试地点");
        testFarm.setChickenCount(10000);
        testFarm.setBreakEvenProfit(BigDecimal.ZERO);
        testFarm = farmRepository.save(testFarm);
    }

    @AfterEach
    void tearDown() {
        monthlyProductionRepository.deleteAll();
        monthlyCostRepository.deleteAll();
        farmRepository.deleteAll();
    }

    @Test
    @DisplayName("完整流程：录入成本→确认→月结锁定→计算单斤成本利润→连续亏损触发预警")
    void testFullCostProfitFlowWithLossWarning() {
        BigDecimal feedCost = new BigDecimal("80000.00");
        BigDecimal laborCost = new BigDecimal("20000.00");
        BigDecimal vaccinationCost = new BigDecimal("5000.00");
        BigDecimal depreciationCost = new BigDecimal("10000.00");
        BigDecimal otherCost = new BigDecimal("5000.00");
        BigDecimal totalCost = feedCost.add(laborCost).add(vaccinationCost)
                .add(depreciationCost).add(otherCost);
        BigDecimal eggProduction = new BigDecimal("50000.00");
        BigDecimal avgPrice = new BigDecimal("2.00");

        BigDecimal expectedCostPerJin = totalCost.divide(eggProduction, 4, RoundingMode.HALF_UP);
        BigDecimal expectedProfitPerJin = avgPrice.subtract(expectedCostPerJin);
        BigDecimal expectedTotalRevenue = eggProduction.multiply(avgPrice);
        BigDecimal expectedTotalProfit = expectedTotalRevenue.subtract(totalCost);

        System.out.println("=== 步骤1：录入月度成本 ===");
        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH, feedCost, laborCost,
                vaccinationCost, depreciationCost, otherCost);
        MonthlyCost savedCost = costService.saveOrUpdateCost(costRequest);

        assertNotNull(savedCost.getId());
        assertEquals(CostStatus.DRAFT, savedCost.getStatus());
        assertEquals(0, feedCost.compareTo(savedCost.getFeedCost()));
        assertEquals(0, totalCost.compareTo(costService.getTotalCost(savedCost)));
        System.out.println("成本录入成功，状态：" + savedCost.getStatus() + "，总成本：" + totalCost);

        System.out.println("\n=== 步骤2：确认成本 ===");
        MonthlyCost confirmedCost = costService.confirmCost(testFarm.getId(), TEST_MONTH);
        assertEquals(CostStatus.CONFIRMED, confirmedCost.getStatus());
        System.out.println("成本确认成功，状态：" + confirmedCost.getStatus());

        System.out.println("\n=== 步骤3：录入产蛋量和售价 ===");
        MonthlyProductionRequest prodRequest = buildProductionRequest(TEST_MONTH, eggProduction, avgPrice);
        MonthlyProduction savedProduction = productionService.saveOrUpdateProduction(prodRequest);
        assertNotNull(savedProduction.getId());
        assertEquals(0, eggProduction.compareTo(savedProduction.getEggProductionJin()));
        System.out.println("产蛋量录入成功：" + eggProduction + "斤，均价：" + avgPrice + "元/斤");

        System.out.println("\n=== 步骤4：月结锁定 ===");
        MonthlyCost lockedCost = costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);
        assertEquals(CostStatus.MONTHLY_LOCKED, lockedCost.getStatus());
        System.out.println("月结锁定成功，状态：" + lockedCost.getStatus());

        System.out.println("\n=== 步骤5：验证单斤成本和利润 ===");
        assertNotNull(lockedCost.getSnapshotCostPerJin());
        assertNotNull(lockedCost.getSnapshotProfitPerJin());
        assertEquals(0, expectedCostPerJin.compareTo(lockedCost.getSnapshotCostPerJin()),
                "单斤成本计算错误");
        assertEquals(0, expectedProfitPerJin.compareTo(lockedCost.getSnapshotProfitPerJin()),
                "单斤利润计算错误");
        assertEquals(0, expectedTotalRevenue.compareTo(lockedCost.getSnapshotTotalRevenue()),
                "总收入计算错误");
        assertEquals(0, expectedTotalProfit.compareTo(lockedCost.getSnapshotTotalProfit()),
                "总利润计算错误");
        assertTrue(lockedCost.getSnapshotIsLoss(), "应该标记为亏损");
        System.out.println("单斤成本：" + lockedCost.getSnapshotCostPerJin() + "元/斤");
        System.out.println("单斤利润：" + lockedCost.getSnapshotProfitPerJin() + "元/斤");
        System.out.println("是否亏损：" + lockedCost.getSnapshotIsLoss());

        System.out.println("\n=== 步骤6：验证利润计算服务 ===");
        MonthlyProfitDTO profitDTO = profitService.calculateMonthlyProfit(testFarm.getId(), TEST_MONTH);
        assertEquals("MONTHLY_LOCKED", profitDTO.getCostStatus());
        assertEquals(0, expectedCostPerJin.compareTo(profitDTO.getCostPerJin()));
        assertEquals(0, expectedProfitPerJin.compareTo(profitDTO.getProfitPerJin()));
        assertTrue(profitDTO.getIsLoss());
        System.out.println("利润服务计算验证通过");

        System.out.println("\n=== 步骤7：连续3个月亏损触发预警 ===");
        createLockedLossMonth(YearMonth.of(2025, 2), new BigDecimal("50000.00"), new BigDecimal("2.00"));
        createLockedLossMonth(YearMonth.of(2025, 3), new BigDecimal("50000.00"), new BigDecimal("2.00"));

        List<LossWarningDTO> warnings = profitService.getLossWarnings();
        assertFalse(warnings.isEmpty(), "连续3个月亏损应该触发预警");

        Optional<LossWarningDTO> farmWarning = warnings.stream()
                .filter(w -> w.getFarmId().equals(testFarm.getId()))
                .findFirst();
        assertTrue(farmWarning.isPresent(), "测试场应该有预警");
        assertEquals(3, farmWarning.get().getConsecutiveLossMonths(),
                "连续亏损月数应该为3");
        assertEquals(3, farmWarning.get().getLossMonths().size(),
                "亏损月份列表应该有3个月");
        System.out.println("预警触发成功！连续亏损月数：" + farmWarning.get().getConsecutiveLossMonths());
        System.out.println("亏损月份：" + farmWarning.get().getLossMonths());
        System.out.println("预警建议：" + farmWarning.get().getSuggestion());

        System.out.println("\n=== 完整流程测试通过！ ===");
    }

    @Test
    @DisplayName("边界测试1：月结锁定后修改成本必须被挡回")
    void testLockedCostModificationBlocked() {
        System.out.println("=== 测试：月结锁定后修改成本被挡回 ===");

        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH,
                new BigDecimal("10000"), new BigDecimal("5000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        costService.saveOrUpdateCost(costRequest);

        MonthlyProductionRequest prodRequest = buildProductionRequest(TEST_MONTH,
                new BigDecimal("10000"), new BigDecimal("3.00"));
        productionService.saveOrUpdateProduction(prodRequest);

        costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);

        MonthlyCostRequest updateRequest = buildCostRequest(TEST_MONTH,
                new BigDecimal("20000"), new BigDecimal("5000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            costService.saveOrUpdateCost(updateRequest);
        }, "月结锁定后修改成本应该抛出异常");

        assertEquals("该月已月结锁定，无法修改", exception.getMessage());
        System.out.println("修改成本被成功挡回，异常信息：" + exception.getMessage());

        IllegalStateException confirmException = assertThrows(IllegalStateException.class, () -> {
            costService.confirmCost(testFarm.getId(), TEST_MONTH);
        }, "月结锁定后确认成本应该抛出异常");
        System.out.println("确认成本被成功挡回，异常信息：" + confirmException.getMessage());

        MonthlyCost lockedCost = monthlyCostRepository
                .findByFarmIdAndCostMonth(testFarm.getId(), TEST_MONTH).orElseThrow();
        assertEquals(0, new BigDecimal("10000").compareTo(lockedCost.getFeedCost()),
                "锁定后的成本不应该被修改");
        assertEquals(CostStatus.MONTHLY_LOCKED, lockedCost.getStatus());
        System.out.println("数据验证通过，锁定后的数据未被篡改");
    }

    @Test
    @DisplayName("边界测试1.5：月结锁定后修改产蛋量必须被挡回")
    void testLockedProductionModificationBlocked() {
        System.out.println("=== 测试：月结锁定后修改产蛋量被挡回 ===");

        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH,
                new BigDecimal("10000"), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        costService.saveOrUpdateCost(costRequest);

        MonthlyProductionRequest prodRequest = buildProductionRequest(TEST_MONTH,
                new BigDecimal("10000"), new BigDecimal("3.00"));
        productionService.saveOrUpdateProduction(prodRequest);

        costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);

        MonthlyProductionRequest updateRequest = buildProductionRequest(TEST_MONTH,
                new BigDecimal("20000"), new BigDecimal("4.00"));

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            productionService.saveOrUpdateProduction(updateRequest);
        }, "月结锁定后修改产蛋量应该抛出异常");

        assertEquals("该月已月结锁定，无法修改产蛋量和售价", exception.getMessage());
        System.out.println("修改产蛋量被成功挡回，异常信息：" + exception.getMessage());

        MonthlyProduction production = monthlyProductionRepository
                .findByFarmIdAndProductionMonth(testFarm.getId(), TEST_MONTH).orElseThrow();
        assertEquals(0, new BigDecimal("10000").compareTo(production.getEggProductionJin()),
                "锁定后的产蛋量不应该被修改");
        System.out.println("数据验证通过，锁定后的产蛋量未被篡改");
    }

    @Test
    @DisplayName("边界测试2：产蛋量为零时单斤成本不能算成无穷大")
    void testZeroEggProductionNoInfinity() {
        System.out.println("=== 测试：产蛋量为零时单斤成本处理 ===");

        BigDecimal totalCost = new BigDecimal("50000.00");
        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH,
                totalCost, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        costService.saveOrUpdateCost(costRequest);
        costService.confirmCost(testFarm.getId(), TEST_MONTH);

        MonthlyProductionRequest prodRequest = buildProductionRequest(TEST_MONTH,
                BigDecimal.ZERO, new BigDecimal("3.00"));
        productionService.saveOrUpdateProduction(prodRequest);

        System.out.println("总成本：" + totalCost + "元，产蛋量：0斤");

        MonthlyCost lockedCost = costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);

        assertNull(lockedCost.getSnapshotCostPerJin(),
                "产蛋量为0时，单斤成本应该为null而不是无穷大");
        assertNull(lockedCost.getSnapshotProfitPerJin(),
                "产蛋量为0时，单斤利润应该为null");
        assertNull(lockedCost.getSnapshotTotalProfit(),
                "产蛋量为0时，总利润应该为null");
        assertNull(lockedCost.getSnapshotIsLoss(),
                "产蛋量为0时，亏损标记应该为null");

        assertEquals(CostStatus.MONTHLY_LOCKED, lockedCost.getStatus());
        assertEquals(0, BigDecimal.ZERO.compareTo(lockedCost.getSnapshotTotalRevenue()),
                "产蛋量为0时总收入应该为0");
        assertEquals(0, BigDecimal.ZERO.compareTo(lockedCost.getSnapshotEggProductionJin()),
                "产蛋量快照应该为0");

        System.out.println("单斤成本：" + lockedCost.getSnapshotCostPerJin());
        System.out.println("单斤利润：" + lockedCost.getSnapshotProfitPerJin());
        System.out.println("是否亏损：" + lockedCost.getSnapshotIsLoss());
        System.out.println("产蛋量为0时的边界处理正确，未出现无穷大");

        MonthlyProfitDTO profitDTO = profitService.calculateMonthlyProfit(testFarm.getId(), TEST_MONTH);
        assertNull(profitDTO.getCostPerJin(), "利润服务也应该返回null");
        assertNull(profitDTO.getProfitPerJin());
        System.out.println("利润服务验证通过");
    }

    @Test
    @DisplayName("边界测试3：连续亏损满3个月才触发预警，差1个月不能触发")
    void testLossWarningThreshold() {
        System.out.println("=== 测试：连续亏损预警阈值（默认3个月） ===");

        System.out.println("\n--- 测试1：连续2个月亏损，不应触发预警 ---");
        createLockedLossMonth(YearMonth.of(2025, 1), new BigDecimal("50000.00"), new BigDecimal("2.00"));
        createLockedLossMonth(YearMonth.of(2025, 2), new BigDecimal("50000.00"), new BigDecimal("2.00"));

        List<LossWarningDTO> warningsAfter2Months = profitService.getLossWarnings();
        Optional<LossWarningDTO> warningAfter2Months = warningsAfter2Months.stream()
                .filter(w -> w.getFarmId().equals(testFarm.getId()))
                .findFirst();
        assertFalse(warningAfter2Months.isPresent(),
                "连续亏损2个月不应该触发预警，当前预警数：" + warningsAfter2Months.size());
        System.out.println("连续2个月亏损，未触发预警（正确）");

        System.out.println("\n--- 测试2：连续3个月亏损，应该触发预警 ---");
        createLockedLossMonth(YearMonth.of(2025, 3), new BigDecimal("50000.00"), new BigDecimal("2.00"));

        List<LossWarningDTO> warningsAfter3Months = profitService.getLossWarnings();
        Optional<LossWarningDTO> warningAfter3Months = warningsAfter3Months.stream()
                .filter(w -> w.getFarmId().equals(testFarm.getId()))
                .findFirst();
        assertTrue(warningAfter3Months.isPresent(), "连续亏损3个月应该触发预警");
        assertEquals(3, warningAfter3Months.get().getConsecutiveLossMonths());
        System.out.println("连续3个月亏损，成功触发预警，连续月数：" +
                warningAfter3Months.get().getConsecutiveLossMonths());

        System.out.println("\n--- 测试3：中间有1个月盈利，连续亏损中断，重新计数 ---");
        createLockedProfitMonth(YearMonth.of(2025, 4), new BigDecimal("50000.00"), new BigDecimal("5.00"));
        createLockedLossMonth(YearMonth.of(2025, 5), new BigDecimal("50000.00"), new BigDecimal("2.00"));
        createLockedLossMonth(YearMonth.of(2025, 6), new BigDecimal("50000.00"), new BigDecimal("2.00"));

        List<LossWarningDTO> warningsAfterInterruption = profitService.getLossWarnings();
        Optional<LossWarningDTO> warningAfterInterruption = warningsAfterInterruption.stream()
                .filter(w -> w.getFarmId().equals(testFarm.getId()))
                .findFirst();
        assertFalse(warningAfterInterruption.isPresent(),
                "连续亏损被盈利中断后，只有2个月亏损不应触发预警");
        System.out.println("中间盈利后连续亏损被重置，当前连续亏损2个月，未触发预警（正确）");

        System.out.println("\n--- 测试4：补足到3个月，再次触发预警 ---");
        createLockedLossMonth(YearMonth.of(2025, 7), new BigDecimal("50000.00"), new BigDecimal("2.00"));

        List<LossWarningDTO> warningsAfterReset = profitService.getLossWarnings();
        Optional<LossWarningDTO> warningAfterReset = warningsAfterReset.stream()
                .filter(w -> w.getFarmId().equals(testFarm.getId()))
                .findFirst();
        assertTrue(warningAfterReset.isPresent(), "重新累计3个月亏损应该触发预警");
        assertEquals(3, warningAfterReset.get().getConsecutiveLossMonths());
        System.out.println("重新累计3个月亏损，再次触发预警");

        System.out.println("\n阈值测试全部通过！");
    }

    @Test
    @DisplayName("状态流转测试：DRAFT → CONFIRMED → MONTHLY_LOCKED")
    void testStatusTransition() {
        System.out.println("=== 测试：成本状态流转 ===");

        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH,
                new BigDecimal("1000"), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

        MonthlyCost draft = costService.saveOrUpdateCost(costRequest);
        assertEquals(CostStatus.DRAFT, draft.getStatus(), "初始状态应为草稿");
        System.out.println("初始状态：" + draft.getStatus());

        MonthlyCost confirmed = costService.confirmCost(testFarm.getId(), TEST_MONTH);
        assertEquals(CostStatus.CONFIRMED, confirmed.getStatus(), "确认后应为已确认");
        System.out.println("确认后状态：" + confirmed.getStatus());

        MonthlyProductionRequest prodRequest = buildProductionRequest(TEST_MONTH,
                new BigDecimal("1000"), new BigDecimal("3.00"));
        productionService.saveOrUpdateProduction(prodRequest);

        MonthlyCost locked = costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);
        assertEquals(CostStatus.MONTHLY_LOCKED, locked.getStatus(), "月结后应为已锁定");
        System.out.println("月结后状态：" + locked.getStatus());

        MonthlyCost lockedAgain = costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);
        assertEquals(CostStatus.MONTHLY_LOCKED, lockedAgain.getStatus(),
                "重复月结应该保持锁定状态");
        System.out.println("重复月结状态不变：" + lockedAgain.getStatus());

        System.out.println("状态流转测试通过！");
    }

    @Test
    @DisplayName("成本计算验证：各项成本正确累加")
    void testCostCalculation() {
        System.out.println("=== 测试：成本计算正确性 ===");

        BigDecimal feed = new BigDecimal("12345.67");
        BigDecimal labor = new BigDecimal("7654.33");
        BigDecimal vaccination = new BigDecimal("1000.00");
        BigDecimal depreciation = new BigDecimal("5000.00");
        BigDecimal other = new BigDecimal("2500.50");
        BigDecimal expectedTotal = new BigDecimal("28500.50");

        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH,
                feed, labor, vaccination, depreciation, other);
        MonthlyCost saved = costService.saveOrUpdateCost(costRequest);

        assertEquals(0, expectedTotal.compareTo(costService.getTotalCost(saved)),
                "总成本计算错误");
        System.out.println("饲料：" + feed + " + 人工：" + labor + " + 防疫：" + vaccination +
                " + 折旧：" + depreciation + " + 其他：" + other + " = 总计：" + expectedTotal);
        System.out.println("系统计算：" + costService.getTotalCost(saved));
        System.out.println("成本计算验证通过！");
    }

    @Test
    @DisplayName("利润计算验证：单斤利润和总利润计算正确")
    void testProfitCalculation() {
        System.out.println("=== 测试：利润计算正确性 ===");

        BigDecimal totalCost = new BigDecimal("120000.00");
        BigDecimal eggProduction = new BigDecimal("40000.00");
        BigDecimal avgPrice = new BigDecimal("4.50");

        MonthlyCostRequest costRequest = buildCostRequest(TEST_MONTH,
                totalCost, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        costService.saveOrUpdateCost(costRequest);
        costService.confirmCost(testFarm.getId(), TEST_MONTH);

        MonthlyProductionRequest prodRequest = buildProductionRequest(TEST_MONTH,
                eggProduction, avgPrice);
        productionService.saveOrUpdateProduction(prodRequest);

        MonthlyCost locked = costService.lockMonthlyCost(testFarm.getId(), TEST_MONTH);

        BigDecimal expectedCostPerJin = totalCost.divide(eggProduction, 4, RoundingMode.HALF_UP);
        BigDecimal expectedProfitPerJin = avgPrice.subtract(expectedCostPerJin);
        BigDecimal expectedTotalRevenue = eggProduction.multiply(avgPrice);
        BigDecimal expectedTotalProfit = expectedTotalRevenue.subtract(totalCost);

        assertEquals(0, expectedCostPerJin.compareTo(locked.getSnapshotCostPerJin()),
                "单斤成本计算错误");
        assertEquals(0, expectedProfitPerJin.compareTo(locked.getSnapshotProfitPerJin()),
                "单斤利润计算错误");
        assertEquals(0, expectedTotalRevenue.compareTo(locked.getSnapshotTotalRevenue()),
                "总收入计算错误");
        assertEquals(0, expectedTotalProfit.compareTo(locked.getSnapshotTotalProfit()),
                "总利润计算错误");

        System.out.println("总成本：" + totalCost + "，产蛋量：" + eggProduction + "，均价：" + avgPrice);
        System.out.println("单斤成本：" + expectedCostPerJin + "（实际：" + locked.getSnapshotCostPerJin() + "）");
        System.out.println("单斤利润：" + expectedProfitPerJin + "（实际：" + locked.getSnapshotProfitPerJin() + "）");
        System.out.println("总利润：" + expectedTotalProfit + "（实际：" + locked.getSnapshotTotalProfit() + "）");
        assertFalse(locked.getSnapshotIsLoss(), "应该为盈利状态");
        System.out.println("利润计算验证通过！");
    }

    private MonthlyCostRequest buildCostRequest(YearMonth month, BigDecimal feed, BigDecimal labor,
                                                 BigDecimal vaccination, BigDecimal depreciation, BigDecimal other) {
        MonthlyCostRequest request = new MonthlyCostRequest();
        request.setFarmId(testFarm.getId());
        request.setYear(month.getYear());
        request.setMonth(month.getMonthValue());
        request.setFeedCost(feed);
        request.setLaborCost(labor);
        request.setVaccinationCost(vaccination);
        request.setDepreciationCost(depreciation);
        request.setOtherCost(other);
        return request;
    }

    private MonthlyProductionRequest buildProductionRequest(YearMonth month, BigDecimal production, BigDecimal price) {
        MonthlyProductionRequest request = new MonthlyProductionRequest();
        request.setFarmId(testFarm.getId());
        request.setYear(month.getYear());
        request.setMonth(month.getMonthValue());
        request.setEggProductionJin(production);
        request.setAvgPricePerJin(price);
        return request;
    }

    private void createLockedLossMonth(YearMonth month, BigDecimal eggProduction, BigDecimal avgPrice) {
        BigDecimal totalCost = eggProduction.multiply(new BigDecimal("2.40"));
        createLockedMonth(month, totalCost, eggProduction, avgPrice);
    }

    private void createLockedProfitMonth(YearMonth month, BigDecimal eggProduction, BigDecimal avgPrice) {
        BigDecimal totalCost = eggProduction.multiply(new BigDecimal("2.40"));
        createLockedMonth(month, totalCost, eggProduction, avgPrice);
    }

    private void createLockedMonth(YearMonth month, BigDecimal totalCost,
                                    BigDecimal eggProduction, BigDecimal avgPrice) {
        MonthlyCostRequest costRequest = buildCostRequest(month,
                totalCost, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        costService.saveOrUpdateCost(costRequest);
        costService.confirmCost(testFarm.getId(), month);

        MonthlyProductionRequest prodRequest = buildProductionRequest(month, eggProduction, avgPrice);
        productionService.saveOrUpdateProduction(prodRequest);

        costService.lockMonthlyCost(testFarm.getId(), month);
    }
}
