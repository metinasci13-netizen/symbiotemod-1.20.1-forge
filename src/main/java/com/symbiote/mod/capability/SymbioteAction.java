package com.symbiote.mod.capability;

public enum SymbioteAction {
    NONE(0),
    SURGE(15),
    COMBO_1(8),
    COMBO_2(8),
    COMBO_3(12),
    STRIKE(15),
    GRAB(29),
    SLAM(23);

    public final int durationTicks;

    SymbioteAction(int durationTicks) {
        this.durationTicks = durationTicks;
    }

    public static SymbioteAction byId(int id) {
        SymbioteAction[] vals = values();
        return (id >= 0 && id < vals.length) ? vals[id] : NONE;
    }
}
