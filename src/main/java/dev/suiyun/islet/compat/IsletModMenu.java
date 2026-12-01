package dev.suiyun.islet.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.suiyun.islet.config.IsletConfigScreen;

/** Mod Menu 入口：只有装了 Mod Menu 时才会加载这个类。 */
public class IsletModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return IsletConfigScreen::new;
    }
}
