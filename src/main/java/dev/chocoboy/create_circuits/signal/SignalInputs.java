package dev.chocoboy.create_circuits.signal;

public record SignalInputs(int a, int b, int control) {

    public static final SignalInputs NONE = new SignalInputs(0, 0);

    public SignalInputs(int a, int b) {
        this(a, b, 0);
    }

    public SignalInputs withControl(int control) {
        return new SignalInputs(a, b, control);
    }
}
