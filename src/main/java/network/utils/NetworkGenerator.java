package network.utils;

import network.entity.LinkEntity;
import network.entity.NetworkEntity;
import network.entity.NodeEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Component
public class NetworkGenerator {
    private static final double[] LINK_CAPACITIES = {10, 20, 30, 40, 50, 60};
    private static final double[] NODE_CAPACITIES = {40, 60, 100};
    private static final int MAX_DEGREE = 3;

    private final Random random = new Random();

    public NetworkEntity random(int nodeCount) {
        if (nodeCount < 4 || nodeCount > 40) {
            throw new IllegalArgumentException("Число узлов должно быть от 4 до 40");
        }
        NetworkEntity network = new NetworkEntity();
        for (int id = 1; id <= nodeCount; id++) {
            network.addNode(new NodeEntity(id, pick(NODE_CAPACITIES)));
        }
        //the ring keeps the network connected
        for (int id = 1; id <= nodeCount; id++) {
            network.addLink(id, id % nodeCount + 1, pick(LINK_CAPACITIES));
        }
        int target = nodeCount * 3 / 2;
        for (int attempt = 0; attempt < 1000 && network.getLinks().size() < target; attempt++) {
            int a = random.nextInt(nodeCount) + 1;
            int b = random.nextInt(nodeCount) + 1;
            if (a != b && network.findLink(a, b) == null
                    && network.degree(a) < MAX_DEGREE && network.degree(b) < MAX_DEGREE) {
                network.addLink(a, b, pick(LINK_CAPACITIES));
            }
        }
        layout(network);
        return network;
    }

    public void ensureLayout(NetworkEntity network) {
        for (NodeEntity node : network.getNodes()) {
            if (Double.isNaN(node.getX()) || Double.isNaN(node.getY())) {
                layout(network);
                return;
            }
        }
    }

    //force-directed layout (Fruchterman-Reingold), coordinates are scaled to 0..1
    public void layout(NetworkEntity network) {
        List<NodeEntity> nodes = new ArrayList<>(network.getNodes());
        int n = nodes.size();
        if (n == 0) {
            return;
        }
        Map<Integer, Integer> index = new HashMap<>();
        double[] x = new double[n];
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            index.put(nodes.get(i).getId(), i);
            x[i] = random.nextDouble();
            y[i] = random.nextDouble();
        }
        double k = Math.sqrt(1.0 / n);
        double temperature = 0.1;
        for (int iteration = 0; iteration < 300; iteration++) {
            double[] dx = new double[n];
            double[] dy = new double[n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (i != j) {
                        double ex = x[i] - x[j];
                        double ey = y[i] - y[j];
                        double d = Math.max(Math.hypot(ex, ey), 1e-4);
                        double force = k * k / d;
                        dx[i] += ex / d * force;
                        dy[i] += ey / d * force;
                    }
                }
            }
            for (LinkEntity link : network.getLinks()) {
                int i = index.get(link.getFrom());
                int j = index.get(link.getTo());
                double ex = x[i] - x[j];
                double ey = y[i] - y[j];
                double d = Math.max(Math.hypot(ex, ey), 1e-4);
                double force = d * d / k;
                dx[i] -= ex / d * force;
                dy[i] -= ey / d * force;
                dx[j] += ex / d * force;
                dy[j] += ey / d * force;
            }
            for (int i = 0; i < n; i++) {
                double d = Math.hypot(dx[i], dy[i]);
                if (d > 0) {
                    double scale = Math.min(d, temperature) / d;
                    x[i] += dx[i] * scale;
                    y[i] += dy[i] * scale;
                }
            }
            temperature *= 0.98;
        }
        scale(x);
        scale(y);
        for (int i = 0; i < n; i++) {
            nodes.get(i).setX(x[i]);
            nodes.get(i).setY(y[i]);
        }
    }

    private void scale(double[] values) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (double value : values) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        for (int i = 0; i < values.length; i++) {
            values[i] = max - min > 1e-9 ? (values[i] - min) / (max - min) : 0.5;
        }
    }

    private double pick(double[] values) {
        return values[random.nextInt(values.length)];
    }
}
