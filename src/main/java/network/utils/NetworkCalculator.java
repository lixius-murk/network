package network.utils;

import network.entity.FailureEntity;
import network.entity.LinkEntity;
import network.entity.NetworkEntity;
import network.entity.NodeEntity;
import network.entity.ResultEntity;
import network.entity.StatsEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Component
public class NetworkCalculator {
    private static final double EPS = 1e-7;
    private static final double DUAL_EPS = 1e-4;
    //tiny cost of a flow unit: removes useless cycles from the optimal flow
    private static final double PENALTY = 1e-6;
    private static final int CONSERVATION = 0;
    private static final int LINK = 1;
    private static final int NODE = 2;

    private final SimplexSolver solver = new SimplexSolver();

    //max flow as a linear program: every link gives two arcs (variables),
    //constraints: flow conservation, link capacities, node capacities
    public ResultEntity calculate(NetworkEntity network, int source, int sink) {
        if (source == sink) {
            throw new IllegalArgumentException("Источник и сток должны быть разными узлами");
        }
        if (network.getNode(source) == null || network.getNode(sink) == null) {
            throw new IllegalArgumentException("Источник или сток не найден в сети");
        }

        List<LinkEntity> links = network.getLinks();
        int linkCount = links.size();
        int vars = 2 * linkCount;
        if (vars == 0) {
            return new ResultEntity(0, false, new double[0], new double[0], new HashMap<>(), new TreeSet<>(), new TreeSet<>());
        }
        int[] tail = new int[vars];
        int[] head = new int[vars];
        for (int k = 0; k < linkCount; k++) {
            tail[2 * k] = links.get(k).getFrom();
            head[2 * k] = links.get(k).getTo();
            tail[2 * k + 1] = links.get(k).getTo();
            head[2 * k + 1] = links.get(k).getFrom();
        }

        List<double[]> rows = new ArrayList<>();
        List<Double> limits = new ArrayList<>();
        List<int[]> kinds = new ArrayList<>();

        for (NodeEntity node : network.getNodes()) {
            int v = node.getId();
            if (v != source && v != sink) {
                double[] out = new double[vars];
                double[] in = new double[vars];
                for (int a = 0; a < vars; a++) {
                    if (tail[a] == v) {
                        out[a] = 1;
                        in[a] = -1;
                    }
                    if (head[a] == v) {
                        out[a] = -1;
                        in[a] = 1;
                    }
                }
                //equality "in = out" as two inequalities
                add(rows, limits, kinds, out, 0, CONSERVATION, v);
                add(rows, limits, kinds, in, 0, CONSERVATION, v);
            }
            if (!Double.isInfinite(node.getCapacity())) {
                //traffic of a node: outgoing flow for s, incoming flow for the others
                double[] row = new double[vars];
                for (int a = 0; a < vars; a++) {
                    if ((v == source ? tail[a] : head[a]) == v) {
                        row[a] = 1;
                    }
                }
                add(rows, limits, kinds, row, node.getCapacity(), NODE, v);
            }
        }
        for (int k = 0; k < linkCount; k++) {
            double capacity = links.get(k).getCapacity();
            if (Double.isInfinite(capacity)) {
                continue;
            }
            if (network.isFullDuplex()) {
                double[] forward = new double[vars];
                double[] backward = new double[vars];
                forward[2 * k] = 1;
                backward[2 * k + 1] = 1;
                add(rows, limits, kinds, forward, capacity, LINK, k);
                add(rows, limits, kinds, backward, capacity, LINK, k);
            } else {
                double[] row = new double[vars];
                row[2 * k] = 1;
                row[2 * k + 1] = 1;
                add(rows, limits, kinds, row, capacity, LINK, k);
            }
        }

        double[] c = new double[vars];
        for (int a = 0; a < vars; a++) {
            if (head[a] == sink) {
                c[a] = 1;
            }
            if (tail[a] == sink) {
                c[a] = -1;
            }
        }
        double[][] matrix = rows.toArray(new double[0][]);
        double[] limit = limits.stream().mapToDouble(Double::doubleValue).toArray();

        SimplexSolver.Solution max = solver.maximize(c, matrix, limit);
        if (max.unbounded) {
            return new ResultEntity(Double.POSITIVE_INFINITY, true, new double[linkCount], new double[linkCount],
                    new HashMap<>(), new TreeSet<>(), new TreeSet<>());
        }

        //second run with a small flow cost gives the same F_max without circulations
        double[] cheap = c.clone();
        for (int a = 0; a < vars; a++) {
            cheap[a] -= PENALTY;
        }
        double[] x = solver.maximize(cheap, matrix, limit).x;

        double[] forward = new double[linkCount];
        double[] backward = new double[linkCount];
        for (int k = 0; k < linkCount; k++) {
            double f = clean(x[2 * k]);
            double g = clean(x[2 * k + 1]);
            double common = Math.min(f, g);
            forward[k] = f - common;
            backward[k] = g - common;
        }
        Map<Integer, Double> traffic = new HashMap<>();
        for (NodeEntity node : network.getNodes()) {
            int v = node.getId();
            double sum = 0;
            for (int a = 0; a < vars; a++) {
                if ((v == source ? tail[a] : head[a]) == v) {
                    sum += a % 2 == 0 ? forward[a / 2] : backward[a / 2];
                }
            }
            traffic.put(v, sum);
        }

        //bottlenecks: saturated constraints with positive dual value form the minimum cut
        Set<Integer> bottleneckLinks = new TreeSet<>();
        Set<Integer> bottleneckNodes = new TreeSet<>();
        for (int i = 0; i < kinds.size(); i++) {
            if (max.duals[i] > DUAL_EPS) {
                if (kinds.get(i)[0] == LINK) {
                    bottleneckLinks.add(kinds.get(i)[1]);
                } else if (kinds.get(i)[0] == NODE) {
                    bottleneckNodes.add(kinds.get(i)[1]);
                }
            }
        }
        double value = Math.round(max.value * 1e6) / 1e6;
        return new ResultEntity(value, false, forward, backward, traffic, bottleneckLinks, bottleneckNodes);
    }

    public StatsEntity stats(NetworkEntity network, ResultEntity result, int source, int sink) {
        double bound = Math.min(
                Math.min(network.getNode(source).getCapacity(), network.getNode(sink).getCapacity()),
                Math.min(incidentCapacity(network, source), incidentCapacity(network, sink)));
        double utilization = Double.isInfinite(bound) || bound <= 0 ? Double.NaN : result.value() / bound * 100;

        List<LinkEntity> links = network.getLinks();
        int used = 0;
        int saturated = 0;
        int counted = 0;
        double sum = 0;
        double sumSquares = 0;
        double max = 0;
        for (int k = 0; k < links.size(); k++) {
            double f = result.forward(k);
            double g = result.backward(k);
            if (f + g > EPS) {
                used++;
            }
            double capacity = links.get(k).getCapacity();
            if (Double.isInfinite(capacity)) {
                continue;
            }
            double load = capacity > 0 ? (network.isFullDuplex() ? Math.max(f, g) : f + g) / capacity : 0;
            counted++;
            sum += load;
            sumSquares += load * load;
            max = Math.max(max, load);
            if (load >= 1 - 1e-6) {
                saturated++;
            }
        }
        double average = counted == 0 ? 0 : sum / counted;
        //Jain's fairness index of link loads
        double jain = sumSquares == 0 ? 0 : sum * sum / (counted * sumSquares);
        return new StatsEntity(bound, utilization, used, links.size(), saturated, average * 100, max * 100, jain);
    }

    //F_max after the failure of each link and each node (except s and t), the worst cases first
    public List<FailureEntity> reliability(NetworkEntity network, int source, int sink) {
        ResultEntity base = calculate(network, source, sink);
        if (base.unbounded()) {
            throw new IllegalArgumentException("Поток не ограничен: на пути от s к t нет конечных ёмкостей");
        }
        List<FailureEntity> failures = new ArrayList<>();
        List<LinkEntity> links = network.getLinks();
        for (int k = 0; k < links.size(); k++) {
            NetworkEntity copy = network.copy();
            copy.getLinks().remove(k);
            failures.add(failure("Линия", links.get(k).getFrom() + "–" + links.get(k).getTo(),
                    calculate(copy, source, sink).value(), base.value()));
        }
        for (NodeEntity node : network.getNodes()) {
            if (node.getId() != source && node.getId() != sink) {
                NetworkEntity copy = network.copy();
                copy.removeNode(node.getId());
                failures.add(failure("Узел", String.valueOf(node.getId()),
                        calculate(copy, source, sink).value(), base.value()));
            }
        }
        failures.sort(Comparator.comparingDouble(FailureEntity::flowAfter));
        return failures;
    }

    private FailureEntity failure(String type, String label, double flowAfter, double base) {
        double loss = base > 0 ? (base - flowAfter) / base * 100 : 0;
        return new FailureEntity(type, label, flowAfter, loss);
    }

    private double incidentCapacity(NetworkEntity network, int id) {
        double sum = 0;
        for (LinkEntity link : network.getLinks()) {
            if (link.getFrom() == id || link.getTo() == id) {
                sum += link.getCapacity();
            }
        }
        return sum;
    }

    private double clean(double value) {
        return value < EPS ? 0 : value;
    }

    private void add(List<double[]> rows, List<Double> limits, List<int[]> kinds,
                     double[] row, double limit, int kind, int ref) {
        rows.add(row);
        limits.add(limit);
        kinds.add(new int[]{kind, ref});
    }
}
