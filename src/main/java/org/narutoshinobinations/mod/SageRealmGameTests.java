package org.narutoshinobinations.mod;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Sage Realm's lands (PLAN_SENJUTSU.md part 9): all three exist, each is huge, every shrine stands in its own land. */
@GameTestHolder(NarutoShinobiNationsMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SageRealmGameTests {
    @GameTest(templateNamespace = "forge", template = "empty", timeoutTicks = 20, batch = "sage_realm")
    public static void threeHugeLandsAndTheirShrines(GameTestHelper h) {
        Map<SageRealm.Land, Integer> count = new EnumMap<>(SageRealm.Land.class);
        for (int x = -20000; x <= 20000; x += 400) {
            for (int z = -20000; z <= 20000; z += 400) count.merge(SageRealm.landAt(x, z), 1, Integer::sum);
        }
        h.assertTrue(count.size() == 3 && count.values().stream().allMatch(n -> n > 1500), "All three lands, each a big share: " + count);
        for (SageRealm.Land land : SageRealm.Land.values()) {
            BlockPos spot = SageRealm.shrineSpot(land);
            h.assertTrue(SageRealm.landAt(spot.getX(), spot.getZ()) == land, land + " shrine stands in its own land");
            int same = 0;
            for (int a = 0; a < 16; a++) {   // 300 blocks out in every direction it is mostly still the same land
                double r = Math.toRadians(a * 22.5);
                if (SageRealm.landAt(spot.getX() + Math.cos(r) * 300, spot.getZ() + Math.sin(r) * 300) == land) same++;
            }
            h.assertTrue(same >= 12, land + " is huge around its shrine: " + same + "/16");
        }
        h.assertTrue(SageRealm.landAt(1234, 5678) == SageRealm.landAt(1234, 5678), "The same place is always the same land");
        h.succeed();
    }
}
