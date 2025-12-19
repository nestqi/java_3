package controller;

import model.Elevator;
import model.ElevatorRequest;
import model.Direction;
import model.ElevatorStatus;
import service.Logger;

import java.util.*;
import java.util.concurrent.*;

public class Dispatcher {
    private final List<Elevator> elevators;
    private final BlockingQueue<ElevatorRequest> requestQueue;
    private final int totalFloors;
    private volatile boolean running;
    private final Thread dispatchThread;

    public Dispatcher(List<Elevator> elevators, int totalFloors) {
        this.elevators = new CopyOnWriteArrayList<>(elevators);
        this.requestQueue = new LinkedBlockingQueue<>();
        this.totalFloors = totalFloors;
        this.running = true;
        this.dispatchThread = new Thread(this::dispatchLoop, "Dispatcher-Thread");
    }

    public void submitRequest(ElevatorRequest request) {
        if (!running) {
            throw new IllegalStateException("Диспетчер остановлен");
        }

        if (request.getFloor() > totalFloors || request.getFloor() < 1) {
            throw new IllegalArgumentException("Неверный номер этажа: " + request.getFloor());
        }

        if (request.getTargetFloor() != null &&
                (request.getTargetFloor() > totalFloors || request.getTargetFloor() < 1)) {
            throw new IllegalArgumentException("Неверный целевой этаж: " + request.getTargetFloor());
        }

        try {
            requestQueue.put(request);
            Logger.log("Получен запрос: " + request);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ошибка при отправке запроса", e);
        }
    }

    private void dispatchLoop() {
        Logger.log("Диспетчер запущен");

        while (running && !Thread.currentThread().isInterrupted()) {
            try {
                ElevatorRequest request = requestQueue.poll(100, TimeUnit.MILLISECONDS);
                if (request != null) {
                    dispatchRequest(request);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        Logger.log("Диспетчер остановлен");
    }

    private void dispatchRequest(ElevatorRequest request) {
        Elevator bestElevator = selectBestElevator(request);

        if (bestElevator == null) {
            Logger.log("Не удалось найти подходящий лифт для запроса: " + request);
            // Можно добавить запрос в очередь для повторной обработки
            try {
                Thread.sleep(1000);
                submitRequest(request); // Повторная отправка
            } catch (Exception e) {
                Logger.log("Ошибка при повторной отправке запроса: " + e.getMessage());
            }
            return;
        }

        Logger.log(String.format(
                "Запрос %s назначен лифту %d",
                request, bestElevator.getId()
        ));

        bestElevator.addRequest(request);
    }

    private Elevator selectBestElevator(ElevatorRequest request) {
        Elevator best = null;
        int bestScore = Integer.MAX_VALUE;

        for (Elevator elevator : elevators) {
            int score = calculateScore(elevator, request);

            if (score < bestScore) {
                bestScore = score;
                best = elevator;
            }
        }

        return best;
    }

    private int calculateScore(Elevator elevator, ElevatorRequest request) {
        int distance = Math.abs(elevator.getCurrentFloor() - request.getFloor());
        int score = distance * 10;

        // Бонусы/штрафы
        if (elevator.getStatus() == ElevatorStatus.IDLE) {
            score -= 50;
        }

        if (elevator.getStatus() == ElevatorStatus.MAINTENANCE) {
            score += 1000;
        }

        if (elevator.getDirection() != Direction.NONE &&
                elevator.getDirection() != request.getDirection()) {
            score += 30;
        }

        if (elevator.getPassengerCount() >= elevator.getPassengerCount()) {
            score += 50;
        }

        // Бонус за движение в нужном направлении
        if (elevator.getDirection() == request.getDirection()) {
            boolean isOnTheWay = (request.getDirection() == Direction.UP &&
                    request.getFloor() >= elevator.getCurrentFloor()) ||
                    (request.getDirection() == Direction.DOWN &&
                            request.getFloor() <= elevator.getCurrentFloor());
            if (isOnTheWay) {
                score -= 25;
            }
        }

        return score;
    }

    public void start() {
        dispatchThread.start();
    }

    public void shutdown() {
        running = false;
        dispatchThread.interrupt();
        try {
            dispatchThread.join(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public List<Elevator> getElevators() {
        return new ArrayList<>(elevators);
    }
}