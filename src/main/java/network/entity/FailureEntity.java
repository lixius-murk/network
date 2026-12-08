package network.entity;

public class FailureEntity {
    private final String type;
    private final String label;
    private final double flowAfter;
    private final double lossPercent;

    public FailureEntity(String type, String label, double flowAfter, double lossPercent) {
        this.type = type;
        this.label = label;
        this.flowAfter = flowAfter;
        this.lossPercent = lossPercent;
    }

    public String type() {
        return type;
    }

    public String label() {
        return label;
    }

    public double flowAfter() {
        return flowAfter;
    }

    public double lossPercent() {
        return lossPercent;
    }
}
