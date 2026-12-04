package id.jarvis.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Hanya dimuat kalau Mod Menu terpasang. */
public class ModMenuJarvis implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return PengaturanScreen::new;
    }
}
