package controller;

import model.*;
import service.Logger;
import util.Config;

import java.util.*;
import java.util.concurrent.*;

public class ElevatorController {
    private final List<Elevator> elevators;
    private final Dispatcher dispatcher;
    private final int totalFloors;
    private final ThreadPoolExecutor simulationExecutor;
    private final Random random;

    public ElevatorController(int elevatorCount, int totalFloors, int capacity) {
        this.totalFloors = totalFloors;
        this.elevators = new ArrayList<>();
        this.random = new Random();

        Config config = Config.getInstance();

        // Инициализация лифтов
        for (int i = 1; i <= elevatorCount; i++) {
            int startFloor = random.nextInt(totalFloors) + 1;
            Elevator elevator = new Elevator(i, startFloor, capacity);

            // Настройка приоритетных этажей
            elevator.addPriorityFloor(1); // Первый этаж
            elevator.addPriorityFloor(totalFloors); // Последний этаж

            elevators.add(elevator);
        }

        this.dispatcher = new Dispatcher(elevators, totalFloors);
        this.simulationExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(2);
    }

    public void startSystem() {
        Logger.log("Запуск системы управления лифтами...");

        // Запуск лифтов
        for (Elevator elevator : elevators) {
            new Thread(elevator, "Elevator-" + elevator.getId()).start();
        }

        // Запуск диспетчера
        dispatcher.start();

        Logger.log(String.format(
                "Система запущена: %d лифтов, %d этажей",
                elevators.size(), totalFloors
        ));
    }

    public void callElevator(int floor, Direction direction) {
        ElevatorRequest request = new ElevatorRequest(floor, direction);
        dispatcher.submitRequest(request);
    }

    public void callElevator(int floor, Direction direction, int targetFloor) {
        ElevatorRequest request = new ElevatorRequest(floor, direction, targetFloor);
        dispatcher.submitRequest(request);
    }

    public void simulateRequests(int requestCount) {
        simulationExecutor.execute(() -> {
            Logger.log("Начало симуляции " + requestCount + " запросов");

            for (int i = 0; i < requestCount; i++) {
                try {
                    int fromFloor = random.nextInt(totalFloors) + 1;
                    int toFloor = random.nextInt(totalFloors) + 1;

                    while (toFloor == fromFloor) {
                        toFloor = random.nextInt(totalFloors) + 1;
                    }

                    Direction direction = (toFloor > fromFloor) ? Direction.UP : Direction.DOWN;

                    callElevator(fromFloor, direction, toFloor);

                    // Случайная задержка
                    Thread.sleep(random.nextInt(2000) + 500);

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            Logger.log("Симуляция завершена");
        });
    }

    public void printSystemStatus() {
        System.out.println("\n=== Статус системы управления лифтами ===");
        System.out.printf("Всего этажей: %d\n", totalFloors);
        System.out.printf("Количество лифтов: %d\n\n", elevators.size());

        for (Elevator elevator : elevators) {
            System.out.println(elevator);
        }

        System.out.println("\n=========================================");
    }

    public void shutdownSystem() {
        Logger.log("Остановка системы...");

        // Остановка симуляций
        simulationExecutor.shutdown();
        try {
            if (!simulationExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                simulationExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            simulationExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }

        // Остановка диспетчера
        dispatcher.shutdown();

        // Остановка лифтов
        for (Elevator elevator : elevators) {
            elevator.shutdown();
        }

        // Даем время на завершение
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public List<Elevator> getElevators() {
        return Collections.unmodifiableList(elevators);
    }
}