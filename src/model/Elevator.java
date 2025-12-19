package model;

import service.Logger;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.*;

public class Elevator implements Runnable {
    private final int id;
    private int currentFloor;
    private Direction direction;
    private ElevatorStatus status;
    private final TreeSet<Integer> targetFloors;
    private final BlockingQueue<ElevatorRequest> requestQueue;
    private final Lock lock;
    private final Condition hasRequests;
    private int capacity;
    private int currentPassengers;
    private final Set<Integer> priorityFloors;
    private volatile boolean running;

    public Elevator(int id, int startingFloor, int capacity) {
        this.id = id;
        this.currentFloor = startingFloor;
        this.direction = Direction.NONE;
        this.status = ElevatorStatus.IDLE;
        this.targetFloors = new TreeSet<>();
        this.requestQueue = new LinkedBlockingQueue<>();
        this.lock = new ReentrantLock(true);
        this.hasRequests = lock.newCondition();
        this.capacity = Math.max(capacity, 1);
        this.currentPassengers = 0;
        this.priorityFloors = ConcurrentHashMap.newKeySet();
        this.running = true;
    }

    public void addTargetFloor(int floor) {
        lock.lock();
        try {
            if (floor == currentFloor) return;

            targetFloors.add(floor);

            if (direction == Direction.NONE) {
                direction = (floor > currentFloor) ? Direction.UP : Direction.DOWN;
            }

            hasRequests.signal();
        } finally {
            lock.unlock();
        }
    }

    public void addRequest(ElevatorRequest request) {
        try {
            requestQueue.put(request);
            lock.lock();
            try {
                hasRequests.signal();
            } finally {
                lock.unlock();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public boolean canAcceptRequest(int floor, Direction requestedDirection) {
        lock.lock();
        try {
            if (status == ElevatorStatus.MAINTENANCE) return false;
            if (currentPassengers >= capacity) return false;
            if (status == ElevatorStatus.IDLE) return true;
            if (direction != requestedDirection) return false;

            return (direction == Direction.UP && floor >= currentFloor) ||
                    (direction == Direction.DOWN && floor <= currentFloor);
        } finally {
            lock.unlock();
        }
    }

    private void processRequests() {
        List<ElevatorRequest> requests = new ArrayList<>();
        requestQueue.drainTo(requests);

        for (ElevatorRequest request : requests) {
            addTargetFloor(request.getFloor());
            if (request.getTargetFloor() != null) {
                addTargetFloor(request.getTargetFloor());
            }
        }
    }

    private void moveToNextFloor() {
        lock.lock();
        try {
            if (targetFloors.isEmpty()) {
                processRequests();
                if (targetFloors.isEmpty()) {
                    direction = Direction.NONE;
                    status = ElevatorStatus.IDLE;
                    return;
                }
            }

            status = ElevatorStatus.MOVING;
            Integer nextFloor = getNextFloor();

            if (nextFloor == null) {
                return;
            }

            // Симуляция движения на один этаж
            int step = (nextFloor > currentFloor) ? 1 : -1;
            currentFloor += step;

        } finally {
            lock.unlock();
        }
    }

    private Integer getNextFloor() {
        if (direction == Direction.UP) {
            return targetFloors.ceiling(currentFloor + 1);
        } else if (direction == Direction.DOWN) {
            return targetFloors.floor(currentFloor - 1);
        }
        return null;
    }

    private boolean shouldStop() {
        lock.lock();
        try {
            if (targetFloors.contains(currentFloor)) {
                return true;
            }

            // Проверка приоритетных этажей
            if (priorityFloors.contains(currentFloor)) {
                // Останавливаемся только если есть запросы в этом направлении
                if (direction == Direction.UP && targetFloors.ceiling(currentFloor) != null) {
                    return true;
                }
                if (direction == Direction.DOWN && targetFloors.floor(currentFloor) != null) {
                    return true;
                }
            }

            return false;
        } finally {
            lock.unlock();
        }
    }

    private void stopAndProcess() {
        lock.lock();
        try {
            status = ElevatorStatus.DOORS_OPEN;
            targetFloors.remove(currentFloor);

            Logger.log(String.format("Лифт %d остановился на этаже %d", id, currentFloor));

            // Симуляция времени на посадку/высадку
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            status = ElevatorStatus.MOVING;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void run() {
        Logger.log(String.format("Лифт %d запущен с этажа %d", id, currentFloor));

        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                lock.lock();
                try {
                    while (targetFloors.isEmpty() && requestQueue.isEmpty() && running) {
                        hasRequests.await(100, TimeUnit.MILLISECONDS);
                    }
                } finally {
                    lock.unlock();
                }

                if (!running) break;

                moveToNextFloor();

                if (shouldStop()) {
                    stopAndProcess();
                }

                // Задержка между этажами
                Thread.sleep(500);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        Logger.log(String.format("Лифт %d остановлен", id));
    }

    public void shutdown() {
        running = false;
        lock.lock();
        try {
            hasRequests.signalAll();
        } finally {
            lock.unlock();
        }
    }

    // Getters
    public int getId() { return id; }
    public int getCurrentFloor() {
        lock.lock();
        try { return currentFloor; }
        finally { lock.unlock(); }
    }
    public Direction getDirection() {
        lock.lock();
        try { return direction; }
        finally { lock.unlock(); }
    }
    public ElevatorStatus getStatus() {
        lock.lock();
        try { return status; }
        finally { lock.unlock(); }
    }
    public int getPassengerCount() {
        lock.lock();
        try { return currentPassengers; }
        finally { lock.unlock(); }
    }
    public int getTargetCount() {
        lock.lock();
        try { return targetFloors.size(); }
        finally { lock.unlock(); }
    }

    public void setMaintenance(boolean maintenance) {
        lock.lock();
        try {
            status = maintenance ? ElevatorStatus.MAINTENANCE : ElevatorStatus.IDLE;
        } finally {
            lock.unlock();
        }
    }

    public void addPriorityFloor(int floor) {
        priorityFloors.add(floor);
    }

    @Override
    public String toString() {
        return String.format(
                "Лифт #%d: этаж %d, %s, %s, пассажиров: %d/%d, целей: %d",
                id, currentFloor, status, direction, currentPassengers, capacity, getTargetCount()
        );
    }
}