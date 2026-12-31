package util;

import model.CreditTransaction;
import model.Skill;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import java.awt.Color;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds JFreeChart visualizations for Time-Credit analytics and skill category breakdowns.
 */
public class ChartHelper {

    private ChartHelper() {
    }

    public static JFreeChart createCreditSummaryChart(String title, List<CreditTransaction> transactions) {
        Map<CreditTransaction.TransactionType, BigDecimal> totals = new EnumMap<>(CreditTransaction.TransactionType.class);
        for (CreditTransaction.TransactionType type : CreditTransaction.TransactionType.values()) {
            totals.put(type, BigDecimal.ZERO);
        }

        if (transactions != null) {
            for (CreditTransaction tx : transactions) {
                if (tx.getTransactionType() != null && tx.getAmount() != null) {
                    totals.put(tx.getTransactionType(), totals.get(tx.getTransactionType()).add(tx.getAmount()));
                }
            }
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (Map.Entry<CreditTransaction.TransactionType, BigDecimal> entry : totals.entrySet()) {
            dataset.addValue(entry.getValue().doubleValue(), "Credits", entry.getKey().name());
        }

        JFreeChart chart = ChartFactory.createBarChart(
                title,
                "Transaction Type",
                "Total Credits",
                dataset,
                PlotOrientation.VERTICAL,
                false,
                true,
                false
        );

        chart.setBackgroundPaint(Color.WHITE);
        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setRangeGridlinePaint(new Color(203, 213, 225));
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, new Color(37, 99, 235));
        renderer.setShadowVisible(false);
        return chart;
    }

    @SuppressWarnings("unchecked")
    public static JFreeChart createCategoryDistributionChart(String title, List<Skill> activeSkills) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (activeSkills != null) {
            for (Skill skill : activeSkills) {
                if (skill.isDeleted()) {
                    continue;
                }
                String category = (skill.getCategory() == null || skill.getCategory().trim().isEmpty())
                        ? "Uncategorized"
                        : skill.getCategory().trim();
                counts.put(category, counts.getOrDefault(category, 0) + 1);
            }
        }

        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        if (counts.isEmpty()) {
            dataset.setValue("No Active Skills", 1);
        } else {
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                dataset.setValue(entry.getKey(), entry.getValue());
            }
        }

        JFreeChart chart = ChartFactory.createPieChart(title, dataset, true, true, false);
        chart.setBackgroundPaint(Color.WHITE);

        PiePlot<String> plot = (PiePlot<String>) chart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{0}: {1} ({2})"));
        plot.setLabelBackgroundPaint(new Color(248, 250, 252));
        return chart;
    }
}
