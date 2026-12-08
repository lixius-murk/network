package network.view;

import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import network.entity.LinkEntity;
import network.entity.NetworkEntity;
import network.entity.NodeEntity;
import network.entity.ResultEntity;
import network.utils.Format;

import java.util.List;

public class GraphView extends Pane {
    private static final double MARGIN = 45;
    private static final double RADIUS = 16;
    private static final double EPS = 1e-7;

    private final Canvas canvas = new Canvas();
    private NetworkEntity network;
    private ResultEntity result;
    private Integer source;
    private Integer sink;

    public GraphView() {
        getChildren().add(canvas);
    }

    public void show(NetworkEntity network, ResultEntity result, Integer source, Integer sink) {
        this.network = network;
        this.result = result;
        this.source = source;
        this.sink = sink;
        draw();
    }

    @Override
    protected void layoutChildren() {
        canvas.setWidth(getWidth());
        canvas.setHeight(getHeight());
        draw();
    }

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.WHITE);
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        if (network == null) {
            return;
        }
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);

        List<LinkEntity> links = network.getLinks();
        for (int k = 0; k < links.size(); k++) {
            drawLink(g, k, links.get(k));
        }
        for (NodeEntity node : network.getNodes()) {
            drawNode(g, node);
        }
    }

    private void drawLink(GraphicsContext g, int k, LinkEntity link) {
        NodeEntity a = network.getNode(link.getFrom());
        NodeEntity b = network.getNode(link.getTo());
        double x1 = px(a);
        double y1 = py(a);
        double x2 = px(b);
        double y2 = py(b);
        double capacity = link.getCapacity();
        double width = Double.isInfinite(capacity) ? 4 : Math.max(1.5, Math.min(9, capacity / 8));

        double flow = 0;
        double load = 0;
        boolean forwardDirection = true;
        if (result != null) {
            double f = result.forward(k);
            double back = result.backward(k);
            flow = f + back;
            forwardDirection = f >= back;
            if (!Double.isInfinite(capacity) && capacity > 0) {
                load = (network.isFullDuplex() ? Math.max(f, back) : f + back) / capacity;
            }
            if (result.bottleneckLinks().contains(k)) {
                g.setStroke(Color.web("#ff9800", 0.55));
                g.setLineWidth(width + 6);
                g.strokeLine(x1, y1, x2, y2);
            }
        }
        g.setStroke(flow > EPS ? Color.hsb(100 * (1 - Math.min(load, 1)), 0.75, load >= 0.999 ? 0.65 : 0.95) : Color.web("#c8c8c8"));
        g.setLineWidth(width);
        g.strokeLine(x1, y1, x2, y2);

        if (flow > EPS) {
            double fromX = forwardDirection ? x1 : x2;
            double fromY = forwardDirection ? y1 : y2;
            double toX = forwardDirection ? x2 : x1;
            double toY = forwardDirection ? y2 : y1;
            arrow(g, fromX + (toX - fromX) * 0.62, fromY + (toY - fromY) * 0.62, toX - fromX, toY - fromY);
        }

        String label = result == null ? Format.number(capacity) : Format.number(flow) + "/" + Format.number(capacity);
        g.setFont(Font.font(11));
        g.setStroke(Color.WHITE);
        g.setLineWidth(3);
        g.strokeText(label, (x1 + x2) / 2, (y1 + y2) / 2 - 8);
        g.setFill(Color.web("#333333"));
        g.fillText(label, (x1 + x2) / 2, (y1 + y2) / 2 - 8);
    }

    private void arrow(GraphicsContext g, double x, double y, double dx, double dy) {
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            return;
        }
        double ux = dx / length;
        double uy = dy / length;
        g.setFill(Color.BLACK);
        g.fillPolygon(
                new double[]{x + ux * 8, x - ux * 6 - uy * 5, x - ux * 6 + uy * 5},
                new double[]{y + uy * 8, y - uy * 6 + ux * 5, y - uy * 6 - ux * 5}, 3);
    }

    private void drawNode(GraphicsContext g, NodeEntity node) {
        int id = node.getId();
        double x = px(node);
        double y = py(node);
        Color fill = Color.web("#90caf9");
        if (source != null && source == id) {
            fill = Color.web("#4caf50");
        } else if (sink != null && sink == id) {
            fill = Color.web("#e53935");
        }
        g.setFill(fill);
        g.fillOval(x - RADIUS, y - RADIUS, 2 * RADIUS, 2 * RADIUS);
        boolean bottleneck = result != null && result.bottleneckNodes().contains(id);
        g.setStroke(bottleneck ? Color.web("#ff9800") : Color.web("#455a64"));
        g.setLineWidth(bottleneck ? 4 : 1.5);
        g.strokeOval(x - RADIUS, y - RADIUS, 2 * RADIUS, 2 * RADIUS);

        g.setFill(Color.BLACK);
        g.setFont(Font.font("System", FontWeight.BOLD, 12));
        g.fillText(String.valueOf(id), x, y);
        g.setFill(Color.web("#1a237e"));
        g.setFont(Font.font(10));
        String traffic = result == null ? Format.number(node.getCapacity())
                : Format.number(result.nodeTraffic(id)) + "/" + Format.number(node.getCapacity());
        g.fillText(traffic, x, y + RADIUS + 9);
    }

    private double px(NodeEntity node) {
        return MARGIN + node.getX() * Math.max(canvas.getWidth() - 2 * MARGIN, 1);
    }

    private double py(NodeEntity node) {
        return MARGIN + node.getY() * Math.max(canvas.getHeight() - 2 * MARGIN, 1);
    }
}
