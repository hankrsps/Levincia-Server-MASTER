import com.ruse.world.content.raids.meridian.MeridianRules;
import static com.ruse.world.content.raids.meridian.MeridianRules.*;

public final class MeridianRulesTest {
    private static int checks;
    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) throw new AssertionError(label);
    }
    public static void main(String[] args) {
        for (int stage = 1; stage <= STAGES; stage++) {
            for (int n = 1; n <= MAX_PARTY; n++) {
                int normal = bossHp(stage,n,Difficulty.NORMAL);
                int elite = bossHp(stage,n,Difficulty.ELITE);
                int nightmare = bossHp(stage,n,Difficulty.NIGHTMARE);
                check(normal > 0 && normal < elite && elite < nightmare, "difficulty scaling");
                check(n == 1 || normal > bossHp(stage,n-1,Difficulty.NORMAL), "party scaling");
                check(contributionThreshold(normal) > 0, "positive threshold");
            }
        }
        check(bossHp(1,1,Difficulty.NORMAL) == 75000, "normal entry HP");
        check(bossHp(3,5,Difficulty.NIGHTMARE) == 1672000, "maximum HP");
        check(hazardDamage(1000,Difficulty.NORMAL,false) == 250, "normal hazard");
        check(hazardDamage(1000,Difficulty.NIGHTMARE,true) == 550, "enraged hazard");
        check(hazardDamage(1,Difficulty.NORMAL,false) == 1, "minimum hit");
        check(hazardDamage(0,Difficulty.NORMAL,false) == 0, "zero health");
        check(fractureHits(10,10,11,11), "near fracture");
        check(!fractureHits(10,10,12,10), "dodged fracture");
        check(polarityHits(10,10,true), "line unsafe");
        check(!polarityHits(10,11,true), "east safe");
        check(polarityHits(10,9,true), "west unsafe");
        check(!polarityHits(10,9,false), "west safe");
        check(collapseHits(10,10,13,13), "collapse boundary");
        check(!collapseHits(10,10,14,10), "collapse dodge");
        for (int mask=0;mask<8;mask++) check(rewardEligible(mask)==(mask==7), "all encounters required");
        check(Difficulty.parse("nIgHtMaRe") == Difficulty.NIGHTMARE, "case insensitive parse");
        check(Difficulty.NORMAL.points() < Difficulty.ELITE.points() && Difficulty.ELITE.points() < Difficulty.NIGHTMARE.points(), "reward scaling");
        boolean rejected=false; try { bossHp(1,6,Difficulty.NORMAL); } catch (IllegalArgumentException ex) { rejected=true; }
        check(rejected,"reject party > 5");
        System.out.println("MeridianRulesTest: " + checks + " checks passed.");
    }
}
