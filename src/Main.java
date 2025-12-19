
import controller.ElevatorController;
import util.Config;
import model.Direction;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== Система управления лифтами ===");

        // Конфигурация
        Config config = Config.getInstance();
        int floors = config.getTotalFloors();
        int elevatorCount = config.getElevatorCount();
        int capacity = config.getElevatorCapacity();

        System.out.printf("Конфигурация: %d этажей, %d лифтов, вместимость %d%n",
                floors, elevatorCount, capacity);

        // Создание и запуск системы
        ElevatorController controller = new ElevatorController(
                elevatorCount, floors, capacity
        );

        controller.startSystem();

        // Интерфейс командной строки
        runCLI(controller);

        // Завершение работы
        controller.shutdownSystem();
        System.out.println("Система завершила работу.");
    }

    private static void runCLI(ElevatorController controller) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        printHelp();

        while (running && scanner.hasNextLine()) {
            System.out.print("\n> ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            String[] parts = input.split("\\s+");
            String command = parts[0].toLowerCase();

            try {
                switch (command) {
                    case "call":
                        handleCallCommand(controller, parts);
                        break;
                    case "status":
                        controller.printSystemStatus();
                        break;
                    case "help":
                        printHelp();
                        break;
                    case "exit":
                    case "quit":
                        running = false;
                        break;
                    case "simulate":
                        int requests = parts.length > 1 ? Integer.parseInt(parts[1]) : 10;
                        controller.simulateRequests(requests);
                        System.out.println("Запущена симуляция " + requests + " запросов");
                        break;
                    default:
                        System.out.println("Неизвестная команда. Введите 'help' для справки.");
                }
            } catch (Exception e) {
                System.out.println("Ошибка: " + e.getMessage());
                System.out.println("Формат: " + getCommandFormat(command));
            }
        }

        scanner.close();
    }

    private static void handleCallCommand(ElevatorController controller, String[] parts) {
        if (parts.length < 3) {
            throw new IllegalArgumentException("Недостаточно параметров");
        }

        int fromFloor = Integer.parseInt(parts[1]);
        String dirStr = parts[2].toLowerCase();

        if (!dirStr.equals("up") && !dirStr.equals("down")) {
            throw new IllegalArgumentException("Направление должно быть 'up' или 'down'");
        }

        Direction direction = dirStr.equals("up") ? Direction.UP : Direction.DOWN;

        if (parts.length > 3) {
            int toFloor = Integer.parseInt(parts[3]);
            controller.callElevator(fromFloor, direction, toFloor);
            System.out.printf("Вызов лифта с этажа %d на этаж %d (%s)%n",
                    fromFloor, toFloor, dirStr);
        } else {
            controller.callElevator(fromFloor, direction);
            System.out.printf("Вызов лифта на этаж %d (%s)%n", fromFloor, dirStr);
        }
    }

    private static String getCommandFormat(String command) {
        switch (command) {
            case "call": return "call <этаж> <up|down> [целевой_этаж]";
            case "simulate": return "simulate [количество_запросов]";
            default: return command;
        }
    }

    private static void printHelp() {
        System.out.println("\nДоступные команды:");
        System.out.println("  call <этаж> <up|down> [целевой_этаж] - Вызвать лифт");
        System.out.println("  status                               - Статус системы");
        System.out.println("  simulate [кол-во]                    - Симуляция запросов");
        System.out.println("  help                                 - Эта справка");
        System.out.println("  exit|quit                            - Выход");
    }
}