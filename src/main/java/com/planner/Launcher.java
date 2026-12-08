package com.planner;

/**
 * Entry point for the packaged jar. JavaFX refuses to start from a main class that
 * extends Application when it is not on the module path, so this thin class calls it instead.
 */
public class Launcher {
    public static void main(String[] args) {
        MainApp.main(args);
    }
}
