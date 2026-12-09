package network.entity;



//у каналов связи можно менять только пропускную способность!!
public class LinkEntity {
    private final int from;
    private final int to;
    private double capacity;

    public LinkEntity(int from, int to, double capacity) {
        this.from = from;
        this.to = to;
        this.capacity = capacity;
    }

    public int getFrom() {
        return from;
    }
    public int getTo() {
        return to;
    }
    public double getCapacity() {
        return capacity;
    }
    public void setCapacity(double capacity) {
        this.capacity = capacity;
    }
}
