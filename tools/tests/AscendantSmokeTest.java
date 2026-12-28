import com.ruse.world.content.ascendant.InventoryPlan;
import com.ruse.world.content.ascendant.RaidPulseState;
import com.ruse.world.content.ascendant.ProgressionLootPolicy;
import com.ruse.world.content.ascendant.TradeSafety;

public final class AscendantSmokeTest {
    static void check(boolean b) { if (!b) throw new AssertionError("Ascendant regression"); }
    public static void main(String[] args) {
        int[] ids=new int[28], amounts=new int[28];
        java.util.Arrays.fill(ids,-1);
        ids[0]=1153;amounts[0]=1;ids[1]=995;amounts[1]=5_000_000;
        InventoryPlan p=new InventoryPlan(ids,amounts);
        check(p.remove(1153,1));check(p.remove(995,2_500_000));check(p.add(22573,1,x->false));
        check(p.ids()[0]==22573 && p.amounts()[1]==2_500_000);
        check(ids[0]==1153 && amounts[1]==5_000_000);
        check(!p.remove(7995,1));check(!p.remove(995,3_000_000));
        check(!p.add(995,Integer.MAX_VALUE,x->true));check(p.amounts()[1]==2_500_000);
        java.util.Arrays.fill(ids,123);java.util.Arrays.fill(amounts,1);
        InventoryPlan full=new InventoryPlan(ids,amounts);
        check(!full.add(22573,1,x->false));
        check(full.remove(123,1));check(full.add(22573,1,x->false));check(full.ids()[0]==22573);
        check(full.ids()[1]==123);
        check(TradeSafety.slot(27,28) && !TradeSafety.slot(28,28) && !TradeSafety.slot(-1,28));
        check(TradeSafety.payout(100,10,20) && !TradeSafety.payout(Integer.MAX_VALUE,2,0) && !TradeSafety.payout(10,-1,0));
        check(!TradeSafety.payout(100,10,Integer.MAX_VALUE-2));
        check(ProgressionLootPolicy.allowed(9001,22577));check(!ProgressionLootPolicy.allowed(9001,22601));
        check(!ProgressionLootPolicy.allowed(9002,22585));check(ProgressionLootPolicy.allowed(9003,22585));
        check(!ProgressionLootPolicy.allowed(9003,22593));check(ProgressionLootPolicy.allowed(9004,22593));
        check(ProgressionLootPolicy.allowed(9005,22603));check(ProgressionLootPolicy.allowed(9001,23402));
        check(ProgressionLootPolicy.allowed(9876,22603));
        RaidPulseState r=new RaidPulseState(), another=new RaidPulseState();
        check(r.tick(71,100)==RaidPulseState.Event.NONE && r.phase()==1);
        check(r.tick(70,100)==RaidPulseState.Event.WARN && r.phase()==2 && r.radius()==1);
        for(int i=0;i<3;i++)check(r.tick(65,100)==RaidPulseState.Event.NONE);
        check(r.tick(50,100)==RaidPulseState.Event.RESOLVE);check(r.damage(100,100)==8);
        check(r.tick(35,100)==RaidPulseState.Event.WARN && r.radius()==2);
        for(int i=0;i<3;i++)check(r.tick(80,100)==RaidPulseState.Event.NONE);
        check(r.tick(90,100)==RaidPulseState.Event.RESOLVE && r.phase()==3);
        check(r.damage(6,100)==5 && r.damage(1,100)==0);
        check(r.tick(0,100)==RaidPulseState.Event.NONE && another.phase()==1);
        check(another.tick(80,100)==RaidPulseState.Event.NONE);
        System.out.println("Ascendant inventory, phase, loot and trade checks passed.");
    }
}
