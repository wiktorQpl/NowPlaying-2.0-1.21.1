package dev.nowplaying;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nowplaying.media.MediaBackend;
import dev.nowplaying.ui.CoverArt;
import dev.nowplaying.ui.Hud;
import dev.nowplaying.ui.PlayerScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NowPlayingClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("nowplaying");
    public static Config config;
    public static MediaBackend media;
    public static KeyMapping menuKey;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        media = MediaBackend.create(FabricLoader.getInstance().getConfigDir().resolve("nowplaying"));
        media.setSonoraOnly(config.sonoraOnly);
        media.start();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.nowplaying.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H,
                "category.nowplaying"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CoverArt.update();
            while (menuKey.consumeClick()) {
                if (client.screen == null) client.setScreen(new PlayerScreen());
            }
        });
        HudRenderCallback.EVENT.register((graphics, delta) -> Hud.render(graphics));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> media.stop());
    }
}
