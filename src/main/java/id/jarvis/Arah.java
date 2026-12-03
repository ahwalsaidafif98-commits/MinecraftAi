package id.jarvis;

/** Panah menuju target, relatif terhadap arah pandang pemain. */
public final class Arah {
    private static final String[] PANAH = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private Arah() {
    }

    /** yaw Minecraft: 0 = +Z, 90 = -X */
    public static String panah(double dx, double dz, float yaw) {
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        int index = (int) Math.floorMod(Math.round((target - yaw) / 45.0), 8L);
        return PANAH[index];
    }
}
