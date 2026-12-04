package com.example;

/**
 * Sample class for demonstrating SpotBugs static analysis.
 */
public class Sample {

    private final String name;

    public Sample(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    /**
     * Returns a greeting message.
     */
    public String greet() {
        return "Hello, " + name + "!";
    }

    public static void main(String[] args) {
        Sample sample = new Sample("World");
        System.out.println(sample.greet());
    }
}
