package network.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;
import javafx.stage.FileChooser;
import network.entity.FailureEntity;
import network.entity.LinkEntity;
import network.entity.NetworkEntity;
import network.entity.NodeEntity;
import network.entity.ResultEntity;
import network.entity.StatsEntity;
import network.repo.NetworkRepo;
import network.utils.Format;
import network.utils.NetworkCalculator;
import network.utils.NetworkGenerator;
import network.view.GraphView;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DashboardController {
    private final NetworkCalculator calculator;
    private final NetworkRepo repo;
    private final NetworkGenerator generator;

    private NetworkEntity network = new NetworkEntity();
    private ResultEntity result;

    @FXML
    private Label titleLabel;
    @FXML
    private GraphView graphView;
    @FXML
    private TextArea logArea;
    @FXML
    private ComboBox<Integer> sourceBox;
    @FXML
    private ComboBox<Integer> sinkBox;
    @FXML
    private CheckBox fullDuplexBox;
    @FXML
    private TabPane tabs;
    @FXML
    private TableView<NodeEntity> nodeTable;
    @FXML
    private TableColumn<NodeEntity, String> nodeIdColumn;
    @FXML
    private TableColumn<NodeEntity, String> nodeDegreeColumn;
    @FXML
    private TableColumn<NodeEntity, String> nodeCapacityColumn;
    @FXML
    private TableColumn<NodeEntity, String> nodeTrafficColumn;
    @FXML
    private TableView<LinkEntity> linkTable;
    @FXML
    private TableColumn<LinkEntity, String> linkFromColumn;
    @FXML
    private TableColumn<LinkEntity, String> linkToColumn;
    @FXML
    private TableColumn<LinkEntity, String> linkCapacityColumn;
    @FXML
    private TableColumn<LinkEntity, String> linkFlowColumn;
    @FXML
    private TableColumn<LinkEntity, String> linkLoadColumn;

    public DashboardController(NetworkCalculator calculator, NetworkRepo repo, NetworkGenerator generator) {
        this.calculator = calculator;
        this.repo = repo;
        this.generator = generator;
    }

    @FXML
    private void initialize() {
        nodeIdColumn.setCellValueFactory(c -> text(String.valueOf(c.getValue().getId())));
        nodeDegreeColumn.setCellValueFactory(c -> text(String.valueOf(network.degree(c.getValue().getId()))));
        nodeCapacityColumn.setCellValueFactory(c -> text(Format.number(c.getValue().getCapacity())));
        nodeTrafficColumn.setCellValueFactory(c -> text(
                result == null ? "0" : Format.number(result.nodeTraffic(c.getValue().getId()))));
        linkFromColumn.setCellValueFactory(c -> text(String.valueOf(c.getValue().getFrom())));
        linkToColumn.setCellValueFactory(c -> text(String.valueOf(c.getValue().getTo())));
        linkCapacityColumn.setCellValueFactory(c -> text(Format.number(c.getValue().getCapacity())));
        linkFlowColumn.setCellValueFactory(c -> text(result == null ? "0" : flowText(c.getValue())));
        linkLoadColumn.setCellValueFactory(c -> text(result == null ? "0%" : Format.fixed(load(c.getValue()), 0) + "%"));
        nodeTable.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                onChangeCapacity();
            }
        });
        linkTable.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                onChangeCapacity();
            }
        });
        setNetwork(generator.random(12));
    }

    //topology

    @FXML
    private void onRandom() {
        ask("Случайная сеть", "Число узлов (4–40):", "12").ifPresent(value -> {
            try {
                setNetwork(generator.random(Integer.parseInt(value.trim())));
            } catch (NumberFormatException e) {
                showError("Некорректное число: " + value);
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });
    }

    @FXML
    private void onLoad() {
        File file = chooseFile("Загрузить JSON", false, new FileChooser.ExtensionFilter("JSON", "*.json"));
        if (file != null) {
            try {
                NetworkEntity loaded = repo.load(file);
                generator.ensureLayout(loaded);
                setNetwork(loaded);
            } catch (IOException e) {
                showError("Не удалось прочитать файл: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        }
    }

    @FXML
    private void onSave() {
        File file = chooseFile("Сохранить JSON", true, new FileChooser.ExtensionFilter("JSON", "*.json"));
        if (file != null) {
            try {
                network.setFullDuplex(fullDuplexBox.isSelected());
                repo.save(network, file);
            } catch (IOException e) {
                showError("Не удалось сохранить файл: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onImport() {
        File file = chooseFile("Импорт списка рёбер", false,
                new FileChooser.ExtensionFilter("Список рёбер", "*.txt", "*.csv", "*.edges"));
        if (file != null) {
            try {
                NetworkEntity imported = repo.importEdges(file);
                generator.layout(imported);
                setNetwork(imported);
            } catch (IOException e) {
                showError("Не удалось прочитать файл: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        }
    }

    @FXML
    private void onLayout() {
        generator.layout(network);
        redraw();
    }

    //calculation

    @FXML
    private void onCalculate() {
        try {
            int[] ends = endpoints();
            network.setFullDuplex(fullDuplexBox.isSelected());
            ResultEntity calculated = calculator.calculate(network, ends[0], ends[1]);
            if (calculated.unbounded()) {
                throw new IllegalArgumentException("Поток не ограничен: на пути от s к t нет конечных ёмкостей");
            }
            result = calculated;
            logArea.setText(report(ends[0], ends[1], calculated, calculator.stats(network, calculated, ends[0], ends[1])));
            nodeTable.refresh();
            linkTable.refresh();
            redraw();
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void onReliability() {
        try {
            int[] ends = endpoints();
            network.setFullDuplex(fullDuplexBox.isSelected());
            List<FailureEntity> failures = calculator.reliability(network, ends[0], ends[1]);
            double base = calculator.calculate(network, ends[0], ends[1]).value();
            StringBuilder sb = new StringBuilder();
            sb.append("══ Анализ надёжности: отказы линий и узлов (").append(ends[0]).append(" → ").append(ends[1]).append(") ══\n");
            sb.append("Поток без отказов: ").append(Format.number(base)).append("\n\n");
            for (FailureEntity failure : failures) {
                sb.append(String.format("%-6s %-8s F_max = %-7s потеря %s%%%n", failure.type(), failure.label(),
                        Format.number(failure.flowAfter()), Format.fixed(failure.lossPercent(), 1)));
            }
            String critical = failures.stream().filter(f -> f.lossPercent() >= 99.999)
                    .map(f -> f.type().toLowerCase() + " " + f.label()).collect(Collectors.joining(", "));
            sb.append("\nЕдиные точки отказа (поток падает до 0): ").append(critical.isEmpty() ? "нет" : critical).append("\n");
            logArea.setText(sb.toString());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    @FXML
    private void onEndpointsChanged() {
        result = null;
        redraw();
    }

    @FXML
    private void onDuplexChanged() {
        network.setFullDuplex(fullDuplexBox.isSelected());
        result = null;
        refresh();
    }

    //editing

    @FXML
    private void onAddNode() {
        ask("Новый узел", "Пропускная способность узла (пусто или inf — бесконечность):", "60").ifPresent(value -> {
            try {
                NodeEntity node = new NodeEntity(network.nextNodeId(), Format.capacity(value));
                node.setX(0.1 + Math.random() * 0.8);
                node.setY(0.1 + Math.random() * 0.8);
                network.addNode(node);
                changed();
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });
    }

    @FXML
    private void onAddLink() {
        ask("Новая линия", "Узел  узел  ёмкость (например: 1 5 30):", "").ifPresent(value -> {
            try {
                String[] parts = value.trim().split("[\\s,;]+");
                if (parts.length < 2 || parts.length > 3) {
                    throw new IllegalArgumentException("Ожидается: узел узел [ёмкость]");
                }
                network.addLink(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                        parts.length == 3 ? Format.capacity(parts[2]) : 10);
                changed();
            } catch (NumberFormatException e) {
                showError("Номера узлов должны быть целыми числами");
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });
    }

    @FXML
    private void onChangeCapacity() {
        NodeEntity node = tabs.getSelectionModel().getSelectedIndex() == 0 ? nodeTable.getSelectionModel().getSelectedItem() : null;
        LinkEntity link = tabs.getSelectionModel().getSelectedIndex() == 1 ? linkTable.getSelectionModel().getSelectedItem() : null;
        if (node == null && link == null) {
            showError("Выберите строку в таблице");
            return;
        }
        double current = node != null ? node.getCapacity() : link.getCapacity();
        ask("Изменить ёмкость", "Новая ёмкость (пусто или inf — бесконечность):", Format.number(current)).ifPresent(value -> {
            try {
                double capacity = Format.capacity(value);
                if (node != null) {
                    node.setCapacity(capacity);
                } else {
                    link.setCapacity(capacity);
                }
                changed();
            } catch (IllegalArgumentException e) {
                showError(e.getMessage());
            }
        });
    }

    @FXML
    private void onDelete() {
        if (tabs.getSelectionModel().getSelectedIndex() == 0) {
            NodeEntity node = nodeTable.getSelectionModel().getSelectedItem();
            if (node != null) {
                network.removeNode(node.getId());
                changed();
            }
        } else {
            LinkEntity link = linkTable.getSelectionModel().getSelectedItem();
            if (link != null) {
                network.getLinks().remove(link);
                changed();
            }
        }
    }

    //helpers

    private void setNetwork(NetworkEntity value) {
        network = value;
        fullDuplexBox.setSelected(value.isFullDuplex());
        logArea.clear();
        changed();
    }

    private void changed() {
        result = null;
        refresh();
    }

    private void refresh() {
        Integer s = sourceBox.getValue();
        Integer t = sinkBox.getValue();
        List<Integer> ids = network.getNodes().stream().map(NodeEntity::getId).sorted().toList();
        sourceBox.getItems().setAll(ids);
        sinkBox.getItems().setAll(ids);
        sourceBox.setValue(ids.contains(s) ? s : (ids.isEmpty() ? null : ids.get(0)));
        sinkBox.setValue(ids.contains(t) ? t : (ids.isEmpty() ? null : ids.get(ids.size() / 2)));
        nodeTable.getItems().setAll(network.getNodes().stream()
                .sorted(Comparator.comparingInt(NodeEntity::getId)).toList());
        linkTable.getItems().setAll(network.getLinks());
        nodeTable.refresh();
        linkTable.refresh();
        redraw();
    }

    private void redraw() {
        Integer s = sourceBox.getValue();
        Integer t = sinkBox.getValue();
        graphView.show(network, result, s, t);
        if (result == null || s == null || t == null) {
            titleLabel.setText("Сеть: узлов " + network.getNodes().size() + ", линий " + network.getLinks().size());
        } else {
            titleLabel.setText("F_max(" + s + "→" + t + ") = " + Format.number(result.value())
                    + "  (зелёный = s, красный = t, оранжевый = узкие места)");
        }
    }

    private int[] endpoints() {
        Integer s = sourceBox.getValue();
        Integer t = sinkBox.getValue();
        if (s == null || t == null) {
            throw new IllegalArgumentException("Выберите источник и сток");
        }
        return new int[]{s, t};
    }

    private String report(int s, int t, ResultEntity res, StatsEntity stats) {
        StringBuilder sb = new StringBuilder();
        sb.append("══ Максимальный поток ").append(s).append(" → ").append(t).append(" (метод: линейное программирование) ══\n");
        sb.append("Режим линий: ").append(network.isFullDuplex()
                ? "полнодуплексные (ёмкость в каждую сторону)" : "полудуплексные (общая ёмкость)").append("\n");
        sb.append("F_max = ").append(Format.number(res.value())).append("\n\n");

        sb.append("── Оценка оптимальности ──\n");
        sb.append("Верхняя граница по возможностям s и t: ").append(Format.number(stats.bound())).append("\n");
        if (!Double.isNaN(stats.utilization())) {
            sb.append("Коэффициент использования границы: ").append(Format.fixed(stats.utilization(), 1)).append("%\n");
            sb.append(stats.utilization() >= 99.999
                    ? "  → сеть оптимальна: потенциал s и t используется полностью.\n"
                    : "  → потенциал s и t используется не полностью: поток ограничен узкими местами внутри сети.\n");
        }
        sb.append("Линий задействовано: ").append(stats.usedLinks()).append(" из ").append(stats.totalLinks())
                .append("; насыщено: ").append(stats.saturatedLinks()).append("\n");
        sb.append("Загрузка линий: средняя ").append(Format.fixed(stats.averageLoad(), 1))
                .append("%, максимальная ").append(Format.fixed(stats.maxLoad(), 1)).append("%\n");
        sb.append("Равномерность загрузки (индекс Джайна): ").append(Format.fixed(stats.jainIndex(), 3)).append("\n\n");

        sb.append("── Узкие места (минимальное сечение, по двойственным оценкам ЛП) ──\n");
        sb.append("Линии: ").append(joinOrNone(res.bottleneckLinks().stream()
                .map(k -> network.getLinks().get(k).getFrom() + "–" + network.getLinks().get(k).getTo()).toList())).append("\n");
        sb.append("Узлы:  ").append(joinOrNone(res.bottleneckNodes().stream().map(String::valueOf).toList())).append("\n");
        return sb.toString();
    }

    private String joinOrNone(List<String> items) {
        return items.isEmpty() ? "нет" : String.join(", ", items);
    }

    private String flowText(LinkEntity link) {
        int k = network.getLinks().indexOf(link);
        return k < 0 ? "0" : Format.number(result.forward(k) + result.backward(k));
    }

    private double load(LinkEntity link) {
        int k = network.getLinks().indexOf(link);
        double capacity = link.getCapacity();
        if (k < 0 || Double.isInfinite(capacity) || capacity <= 0) {
            return 0;
        }
        double f = result.forward(k);
        double g = result.backward(k);
        return (network.isFullDuplex() ? Math.max(f, g) : f + g) / capacity * 100;
    }

    private ObservableValue<String> text(String value) {
        return new SimpleStringProperty(value);
    }

    private Optional<String> ask(String title, String prompt, String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.setTitle(title);
        dialog.setHeaderText(prompt);
        return dialog.showAndWait();
    }

    private File chooseFile(String title, boolean save, FileChooser.ExtensionFilter filter) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(filter);
        return save ? chooser.showSaveDialog(logArea.getScene().getWindow())
                : chooser.showOpenDialog(logArea.getScene().getWindow());
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
