package network.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NetworkEntity {
    private final Map<Integer, NodeEntity> nodes = new LinkedHashMap<>();
    private final List<LinkEntity> links = new ArrayList<>();
    private boolean fullDuplex;

    public Collection<NodeEntity> getNodes() {
        return nodes.values();
    }

    public NodeEntity getNode(int id) {
        return nodes.get(id);
    }

    public List<LinkEntity> getLinks() {
        return links;
    }

    public boolean isFullDuplex() {
        return fullDuplex;
    }

    public void setFullDuplex(boolean fullDuplex) {
        this.fullDuplex = fullDuplex;
    }

    public void addNode(NodeEntity node) {
        nodes.put(node.getId(), node);
    }

    public void removeNode(int id) {
        nodes.remove(id);
        links.removeIf(link -> link.getFrom() == id || link.getTo() == id);
    }

    public void addLink(int from, int to, double capacity) {
        if (from == to) {
            throw new IllegalArgumentException("Линия не может соединять узел с самим собой");
        }
        if (!nodes.containsKey(from) || !nodes.containsKey(to)) {
            throw new IllegalArgumentException("Узел не найден: " + from + " или " + to);
        }
        if (findLink(from, to) != null) {
            throw new IllegalArgumentException("Линия " + from + "–" + to + " уже существует");
        }
        links.add(new LinkEntity(from, to, capacity));
    }

    public LinkEntity findLink(int a, int b) {
        for (LinkEntity link : links) {
            if ((link.getFrom() == a && link.getTo() == b) || (link.getFrom() == b && link.getTo() == a)) {
                return link;
            }
        }
        return null;
    }

    public int degree(int id) {
        int degree = 0;
        for (LinkEntity link : links) {
            if (link.getFrom() == id || link.getTo() == id) {
                degree++;
            }
        }
        return degree;
    }

    public int nextNodeId() {
        return nodes.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
    }

    public NetworkEntity copy() {
        NetworkEntity copy = new NetworkEntity();
        copy.fullDuplex = fullDuplex;
        for (NodeEntity node : nodes.values()) {
            NodeEntity clone = new NodeEntity(node.getId(), node.getCapacity());
            clone.setX(node.getX());
            clone.setY(node.getY());
            copy.addNode(clone);
        }
        for (LinkEntity link : links) {
            copy.links.add(new LinkEntity(link.getFrom(), link.getTo(), link.getCapacity()));
        }
        return copy;
    }
}
