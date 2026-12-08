package network.entity;

public class FirewallRule {
    private final String id;
    private final String action;
    private final String protocol;
    private final String source;
    private final String destination;
    private final String port;
    private final long hits;

    public FirewallRule(String id, String action, String protocol, String source,
                        String destination, String port, long hits) {
        this.id = id;
        this.action = action;
        this.protocol = protocol;
        this.source = source;
        this.destination = destination;
        this.port = port;
        this.hits = hits;
    }

    public String id() {
        return id;
    }

    public String action() {
        return action;
    }

    public String protocol() {
        return protocol;
    }

    public String source() {
        return source;
    }

    public String destination() {
        return destination;
    }

    public String port() {
        return port;
    }

    public long hits() {
        return hits;
    }
}
