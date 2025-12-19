package util;

import java.io.*;
import java.util.Properties;

public class Config {
    private static Config instance;
    private final Properties properties;

    private Config() {
        properties = new Properties();
        loadProperties();
    }

    public static synchronized Config getInstance() {
        if (instance == null) {
            instance = new Config();
        }
        return instance;
    }

    private void loadProperties() {
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (input != null) {
                properties.load(input);
            } else {
                // Значения по умолчанию
                setDefaults();
            }
        } catch (IOException e) {
            setDefaults();
        }
    }

    private void setDefaults() {
        properties.setProperty("elevator.count", "4");
        properties.setProperty("building.floors", "20");
        properties.setProperty("elevator.capacity", "10");
        properties.setProperty("movement.delay.ms", "500");
        properties.setProperty("door.delay.ms", "1500");
        properties.setProperty("log.enabled", "true");
    }

    public int getElevatorCount() {
        return Integer.parseInt(properties.getProperty("elevator.count", "4"));
    }

    public int getTotalFloors() {
        return Integer.parseInt(properties.getProperty("building.floors", "20"));
    }

    public int getElevatorCapacity() {
        return Integer.parseInt(properties.getProperty("elevator.capacity", "10"));
    }

    public long getMovementDelay() {
        return Long.parseLong(properties.getProperty("movement.delay.ms", "500"));
    }

    public long getDoorDelay() {
        return Long.parseLong(properties.getProperty("door.delay.ms", "1500"));
    }

    public boolean isLogEnabled() {
        return Boolean.parseBoolean(properties.getProperty("log.enabled", "true"));
    }
}