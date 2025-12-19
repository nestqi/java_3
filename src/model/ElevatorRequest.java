package model;

public class ElevatorRequest {
    private final int floor;
    private final Direction direction;
    private final Integer targetFloor;
    private final long timestamp;

    public ElevatorRequest(int floor, Direction direction) {
        this(floor, direction, null);
    }

    public ElevatorRequest(int floor, Direction direction, Integer targetFloor) {
        if (floor <= 0) {
            throw new IllegalArgumentException("Этаж должен быть положительным числом");
        }
        if (targetFloor != null && targetFloor <= 0) {
            throw new IllegalArgumentException("Целевой этаж должен быть положительным числом");
        }

        this.floor = floor;
        this.direction = direction;
        this.targetFloor = targetFloor;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters
    public int getFloor() { return floor; }
    public Direction getDirection() { return direction; }
    public Integer getTargetFloor() { return targetFloor; }
    public long getTimestamp() { return timestamp; }
    public boolean isExternal() { return targetFloor == null; }

    @Override
    public String toString() {
        if (isExternal()) {
            return String.format("Вызов с этажа %d (%s)", floor, direction);
        } else {
            return String.format("Запрос с %d на %d (%s)", floor, targetFloor, direction);
        }
    }
}