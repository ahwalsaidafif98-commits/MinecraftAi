package id.izumi.mod.client;

/** Wajah pixel-art Izumi 12x12 untuk dynamic island (0 = normal, 1 = malu, 2 = ngambek). */
final class Faces {
    static final int SIZE = 12;

    private static final String[][] ART = {
            { // normal
                    "..HHHHHHHH..",
                    ".HHhhHHhhHH.",
                    "HHHHHHHHHHHH",
                    "HHHSHHHHSHHH",
                    "HHSSSSSSSSHH",
                    "HHSEESSEESHH",
                    "HHSEWSSEWSHH",
                    "HHSMMSSMMSHH",
                    "HHSBSSSSBSHH",
                    ".HSSSOOSSSH.",
                    "..HSSSSSSH..",
                    "...HHHHHH..."},
            { // malu: mata terpejam, pipi merona
                    "..HHHHHHHH..",
                    ".HHhhHHhhHH.",
                    "HHHHHHHHHHHH",
                    "HHHSHHHHSHHH",
                    "HHSSSSSSSSHH",
                    "HHSSSSSSSSHH",
                    "HHSEESSEESHH",
                    "HHSSSSSSSSHH",
                    "HHBBSSSSBBHH",
                    ".HBBSOOSBBH.",
                    "..HSSSSSSH..",
                    "...HHHHHH..."},
            { // ngambek: alis miring, pipi menggembung
                    "..HHHHHHHH..",
                    ".HHhhHHhhHH.",
                    "HHHHHHHHHHHH",
                    "HHHSHHHHSHHH",
                    "HHSKSSSSKSHH",
                    "HHSEKSSKESHH",
                    "HHSMMSSMMSHH",
                    "HHSSSSSSSSHH",
                    "HHSBSSSSBSHH",
                    ".HSSOOOOSSH.",
                    "..HSSSSSSH..",
                    "...HHHHHH..."}
    };

    private static int color(char c) {
        return switch (c) {
            case 'H' -> 0xFF5D3A99;
            case 'h' -> 0xFF7F5CC0;
            case 'S' -> 0xFFF7D9C6;
            case 'E' -> 0xFF261448;
            case 'M' -> 0xFF8A4DE0;
            case 'W' -> 0xFFFFFFFF;
            case 'B' -> 0xFFF4A3B5;
            case 'O' -> 0xFFC9566F;
            case 'K' -> 0xFF46297A;
            default -> 0;
        };
    }

    static int[][] pixels(int emotion) {
        String[] rows = ART[Math.max(0, Math.min(emotion, ART.length - 1))];
        int[][] px = new int[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                px[y][x] = color(rows[y].charAt(x));
            }
        }
        return px;
    }

    private Faces() {}
}
