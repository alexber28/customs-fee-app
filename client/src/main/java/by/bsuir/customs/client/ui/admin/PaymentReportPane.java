package by.bsuir.customs.client.ui.admin;

import by.bsuir.customs.client.network.ServerConnector;
import by.bsuir.customs.client.util.UiAlerts;
import by.bsuir.customs.common.dto.PaymentReportSummaryDto;
import by.bsuir.customs.common.enums.ProcedureType;
import by.bsuir.customs.common.protocol.CommandType;
import by.bsuir.customs.common.protocol.Response;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Панель формирования сводного аналитического отчёта по платежам с графиками JavaFX (Функция 13).
 */
public class PaymentReportPane extends VBox {

    private final DatePicker fromPicker = new DatePicker(LocalDate.now().minusMonths(1));
    private final DatePicker toPicker = new DatePicker(LocalDate.now());

    private final Label lblDeclCount = new Label("0 / 0");
    private final Label lblFees = new Label("0.00 BYN");
    private final Label lblDuties = new Label("0.00 BYN");
    private final Label lblExcise = new Label("0.00 BYN");
    private final Label lblVat = new Label("0.00 BYN");
    private final Label lblGrandTotal = new Label("0.00 BYN");

    private final PieChart paymentTypePieChart = new PieChart();
    private final BarChart<String, Number> procedureBarChart;

    public PaymentReportPane() {
        setSpacing(14);
        setPadding(new Insets(14));

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel("Таможенная процедура");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Начислено, BYN");
        procedureBarChart = new BarChart<>(xAxis, yAxis);
        procedureBarChart.setTitle("Распределение платежей по процедурам");
        procedureBarChart.setLegendVisible(false);
        procedureBarChart.setAnimated(false);

        paymentTypePieChart.setTitle("Структура начислений по видам платежей");
        paymentTypePieChart.setLabelsVisible(true);
        paymentTypePieChart.setAnimated(false);

        Button generateBtn = new Button("Сформировать сводный отчёт");
        generateBtn.getStyleClass().add("btn-primary");
        generateBtn.setOnAction(e -> loadReport());

        HBox filterBar = new HBox(12,
                new Label("Период с:"), fromPicker,
                new Label("по:"), toPicker,
                generateBtn);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card-pane");

        GridPane kpiGrid = buildKpiGrid();

        HBox chartsBox = new HBox(14, paymentTypePieChart, procedureBarChart);
        HBox.setHgrow(paymentTypePieChart, Priority.ALWAYS);
        HBox.setHgrow(procedureBarChart, Priority.ALWAYS);
        paymentTypePieChart.getStyleClass().add("card-pane");
        procedureBarChart.getStyleClass().add("card-pane");
        VBox.setVgrow(chartsBox, Priority.ALWAYS);

        getChildren().addAll(filterBar, kpiGrid, chartsBox);
        loadReport();
    }

    private GridPane buildKpiGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        for (int i = 0; i < 6; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 6.0);
            grid.getColumnConstraints().add(cc);
        }

        lblGrandTotal.getStyleClass().add("summary-amount");

        grid.add(kpiCard("Всего ДТ / Выпущено", lblDeclCount), 0, 0);
        grid.add(kpiCard("Тамож. сборы (1010/1020)", lblFees), 1, 0);
        grid.add(kpiCard("Пошлины (2010/2030)", lblDuties), 2, 0);
        grid.add(kpiCard("Акцизы (4010)", lblExcise), 3, 0);
        grid.add(kpiCard("Ввозной НДС (5010)", lblVat), 4, 0);
        grid.add(kpiCard("ИТОГО НАЧИСЛЕНО", lblGrandTotal), 5, 0);
        return grid;
    }

    private VBox kpiCard(String caption, Label valueLabel) {
        Label cap = new Label(caption);
        cap.setStyle("-fx-font-size: 11px; -fx-text-fill: #5a6b7c;");
        if (!valueLabel.getStyleClass().contains("summary-amount")) {
            valueLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #16324f;");
        }
        VBox box = new VBox(4, cap, valueLabel);
        box.getStyleClass().add("summary-box");
        return box;
    }

    public void loadReport() {
        PaymentReportSummaryDto.ReportRequest req = new PaymentReportSummaryDto.ReportRequest(
                fromPicker.getValue(), toPicker.getValue());
        Response resp = ServerConnector.getInstance().send(CommandType.GENERATE_PAYMENT_REPORT, req);
        if (!resp.isSuccess()) {
            UiAlerts.error("Ошибка формирования отчёта", resp.getMessage());
            return;
        }
        PaymentReportSummaryDto r = resp.getDataAs(PaymentReportSummaryDto.class);

        lblDeclCount.setText(r.totalDeclarationsCount() + " / " + r.releasedDeclarationsCount());
        lblFees.setText(r.totalFeesByn() + " BYN");
        lblDuties.setText(r.totalDutiesByn() + " BYN");
        lblExcise.setText(r.totalExciseByn() + " BYN");
        lblVat.setText(r.totalVatByn() + " BYN");
        lblGrandTotal.setText(r.grandTotalByn() + " BYN");

        var pieData = FXCollections.<PieChart.Data>observableArrayList();
        addPieSliceIfPositive(pieData, "Сборы (1010/1020)", r.totalFeesByn());
        addPieSliceIfPositive(pieData, "Пошлины (2010/2030)", r.totalDutiesByn());
        addPieSliceIfPositive(pieData, "Акцизы (4010)", r.totalExciseByn());
        addPieSliceIfPositive(pieData, "НДС (5010)", r.totalVatByn());
        paymentTypePieChart.setData(pieData);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        if (r.totalsByProcedure() != null) {
            for (Map.Entry<String, BigDecimal> entry : r.totalsByProcedure().entrySet()) {
                String label = entry.getKey();
                try {
                    label = ProcedureType.valueOf(entry.getKey()).getShortCode();
                } catch (IllegalArgumentException ignored) {
                }
                series.getData().add(new XYChart.Data<>(label, entry.getValue()));
            }
        }
        procedureBarChart.getData().setAll(series);
    }

    private void addPieSliceIfPositive(javafx.collections.ObservableList<PieChart.Data> list, String name, BigDecimal val) {
        if (val != null && val.compareTo(BigDecimal.ZERO) > 0) {
            list.add(new PieChart.Data(name + " (" + val + " BYN)", val.doubleValue()));
        }
    }
}