package network.entity;

public class NodeEntity {
    private final int id;
    private double capacity;
    private double x = Double.NaN;
    private double y = Double.NaN;

    public NodeEntity(int id, double capacity) {
        this.id = id;
        this.capacity = capacity;
    }

    public int getId() {
        return id;
    }

    public double getCapacity() {
        return capacity;
    }

    public void setCapacity(double capacity) {
        this.capacity = capacity;
    }

    //position on the canvas, 0..1
    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }
}
