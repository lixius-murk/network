package network.controller;


import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import network.entity.NetworkEntity;
import network.utils.NetworkCalculator;
import org.springframework.stereotype.Component;

@Component
public class DashboardController {
    private final NetworkCalculator calculator;

    @FXML
    private Label resultLabel;

    public DashboardController(NetworkCalculator calculator) {
        this.calculator = calculator;
    }

    @FXML
    private void onCalculate() {
        NetworkEntity network = new NetworkEntity();
        resultLabel.setText(String.valueOf(calculator.calculate(network).value()));
    }
}
