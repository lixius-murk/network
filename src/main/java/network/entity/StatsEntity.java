package network.entity;

public class StatsEntity {
    private final double bound;
    private final double utilization;
    private final int usedLinks;
    private final int totalLinks;
    private final int saturatedLinks;
    private final double averageLoad;
    private final double maxLoad;
    private final double jainIndex;

    public StatsEntity(double bound, double utilization, int usedLinks, int totalLinks,
                       int saturatedLinks, double averageLoad, double maxLoad, double jainIndex) {
        this.bound = bound;
        this.utilization = utilization;
        this.usedLinks = usedLinks;
        this.totalLinks = totalLinks;
        this.saturatedLinks = saturatedLinks;
        this.averageLoad = averageLoad;
        this.maxLoad = maxLoad;
        this.jainIndex = jainIndex;
    }

    //upper bound of the flow given by capacities of x and y
    public double bound() {
        return bound;
    }

    //F_max / bound, %, NaN if the bound is not finite
    public double utilization() {
        return utilization;
    }

    public int usedLinks() {
        return usedLinks;
    }

    public int totalLinks() {
        return totalLinks;
    }

    public int saturatedLinks() {
        return saturatedLinks;
    }

    //%
    public double averageLoad() {
        return averageLoad;
    }

    //%
    public double maxLoad() {
        return maxLoad;
    }

    public double jainIndex() {
        return jainIndex;
    }
}
