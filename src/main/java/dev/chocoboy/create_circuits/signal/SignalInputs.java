package dev.chocoboy.create_circuits.signal;

public record SignalInputs(int a, int b) {

    public static final SignalInputs NONE = new SignalInputs(0, 0);
}

