package id.perang;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;

public class PerangTest {
    @GameTest(maxTicks = 600)
    public void arena(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Cmd.verbose = true;
        Cmd.run(server, "forceload add " + (Arena.X - Arena.HALF) + " " + (Arena.Z - Arena.HALF)
            + " " + (Arena.X + Arena.HALF) + " " + (Arena.Z + Arena.HALF));
        helper.runAfterDelay(100, () -> {
            Arena.build(server);
            var level = server.overworld();
            for (int[] p : new int[][] {{0, 0, 0}, {-60, 3, 0}, {-36, 1, -32}, {-35, 1, -35}, {-29, 1, -29}}) {
                BlockPos pos = new BlockPos(Arena.X + p[0], Arena.Y + p[1], Arena.Z + p[2]);
                System.out.println("PERIKSA " + p[0] + "," + p[1] + "," + p[2] + " = " + level.getBlockState(pos)
                    + " " + level.getBlockEntity(pos));
            }
            helper.succeed();
        });
    }
}
