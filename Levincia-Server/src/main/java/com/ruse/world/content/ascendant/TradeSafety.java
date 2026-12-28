package com.ruse.world.content.ascendant;
public final class TradeSafety {
    private TradeSafety() {}
    public static boolean slot(int slot,int length) { return slot>=0 && slot<length; }
    public static boolean payout(int unit,int quantity,int existing) {
        return unit>0 && quantity>0 && existing>=0 && (long)unit*quantity+existing<Integer.MAX_VALUE;
    }
}
