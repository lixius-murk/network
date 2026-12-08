package network.entity;

import java.util.Map;
import java.util.Set;

public class ResultEntity {
    private final double value;
    private final boolean unbounded;
    private final double[] forward;
    private final double[] backward;
    private final Map<Integer, Double> traffic;
    private final Set<Integer> bottleneckLinks;
    private final Set<Integer> bottleneckNodes;

    public ResultEntity(double value, boolean unbounded, double[] forward, double[] backward,
                        Map<Integer, Double> traffic, Set<Integer> bottleneckLinks, Set<Integer> bottleneckNodes) {
        this.value = value;
        this.unbounded = unbounded;
        this.forward = forward;
        this.backward = backward;
        this.traffic = traffic;
        this.bottleneckLinks = bottleneckLinks;
        this.bottleneckNodes = bottleneckNodes;
    }

    //maximum flow F_max
    public double value() {
        return value;
    }

    public boolean unbounded() {
        return unbounded;
    }

    //flow along link k in direction from -> to
    public double forward(int k) {
        return forward[k];
    }

    //flow along link k in direction to -> from
    public double backward(int k) {
        return backward[k];
    }

    public double nodeTraffic(int id) {
        return traffic.getOrDefault(id, 0.0);
    }

    //indexes of links in network.getLinks()
    public Set<Integer> bottleneckLinks() {
        return bottleneckLinks;
    }

    public Set<Integer> bottleneckNodes() {
        return bottleneckNodes;
    }
}
