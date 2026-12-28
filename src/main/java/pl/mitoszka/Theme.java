package pl.mitoszka;

public class Theme {
    public static final String[] ACCENTS = {"Miętowy", "Czerwony", "Niebieski", "Różowy", "Żółty", "Fioletowy", "Biały"};
    private static final int[] ACCENT_COLORS = {
            0xFFA8F0C8, 0xFFFF7070, 0xFF70B0FF, 0xFFFF80D0, 0xFFFFE060, 0xFFC090FF, 0xFFFFFFFF};
    public static final String[] BACKGROUNDS = {"Granatowe", "Czarne", "Fioletowe", "Zielone", "Czerwone"};
    // nagłówek, wiersz, włączony, najechany
    private static final int[][] BG = {
            {0xFF04122A, 0xF0071C38, 0xF00F3555, 0xF0164A6E},
            {0xFF050505, 0xF0101010, 0xF0222222, 0xF0383838},
            {0xFF140A28, 0xF01E1038, 0xF0351C5C, 0xF04A2A7A},
            {0xFF041A10, 0xF0072818, 0xF00F4530, 0xF0165E42},
            {0xFF2A0408, 0xF0380710, 0xF0550F1C, 0xF06E1628}};

    static int accent() {
        return ACCENT_COLORS[Math.floorMod(Mitoszka.config.accent, ACCENT_COLORS.length)];
    }

    static int bg(int shade) {
        return BG[Math.floorMod(Mitoszka.config.background, BG.length)][shade];
    }
}
