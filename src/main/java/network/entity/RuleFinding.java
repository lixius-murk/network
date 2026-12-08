package network.entity;

public class RuleFinding {
    private final String ruleId;
    private final String type;
    private final String message;

    public RuleFinding(String ruleId, String type, String message) {
        this.ruleId = ruleId;
        this.type = type;
        this.message = message;
    }

    public String ruleId() {
        return ruleId;
    }

    public String type() {
        return type;
    }

    public String message() {
        return message;
    }

    @Override
    public String toString() {
        return "[" + type + "] правило " + ruleId + ": " + message;
    }
}
