package dev.suiyun.islet;

import com.mojang.blaze3d.platform.InputConstants;
import dev.suiyun.islet.config.IsletConfig;
import dev.suiyun.islet.config.IsletConfigScreen;
import dev.suiyun.islet.net.ContainerCache;
import dev.suiyun.islet.net.ContainerContentPayload;
import dev.suiyun.islet.net.ContainerRequestPayload;
import dev.suiyun.islet.net.JukeboxStatePayload;
import dev.suiyun.islet.music.ExternalMusicWatcher;
import dev.suiyun.islet.music.JukeboxWatcher;
import dev.suiyun.islet.notify.NotificationHooks;
import dev.suiyun.islet.render.IsletRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IsletClient implements ClientModInitializer {

    public static final String MOD_ID = "islet";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        IsletConfig.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.islet.toggle",
                InputConstants.Type.KEYSYM,
                // 默认不占用任何按键：功能还在，玩家自己去「按键设置」里绑
                InputConstants.UNKNOWN.getValue(),
                category
        ));

        KeyMapping openConfig = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.islet.config",
                InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(),
                category
        ));

        // 老版本默认绑的是 I / O。清理必须等 Options 从磁盘读完再做，所以挂在 CLIENT_STARTED 上。
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            IsletConfig current = IsletConfig.get();
            if (current.keyDefaultsCleared) {
                return;
            }
            clearLegacyDefault(toggle, "key.keyboard.i");
            clearLegacyDefault(openConfig, "key.keyboard.o");
            current.keyDefaultsCleared = true;
            IsletConfig.save();
            client.options.save();
        });

        ClientPlayNetworking.registerGlobalReceiver(ContainerContentPayload.TYPE, (payload, context) ->
                ContainerCache.put(payload.pos(), payload.size(), payload.items()));

        ClientPlayNetworking.registerGlobalReceiver(JukeboxStatePayload.TYPE, (payload, context) ->
                context.client().execute(() -> JukeboxWatcher.acceptServerState(payload)));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                IsletConfig config = IsletConfig.get();
                config.enabled = !config.enabled;
                IsletConfig.save();
            }

            while (openConfig.consumeClick()) {
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.setScreen(new IsletConfigScreen(minecraft.screen));
            }

            if (client.level == null || client.hitResult == null) {
                return;
            }
            if (client.hitResult instanceof BlockHitResult blockHit) {
                BlockPos pos = blockHit.getBlockPos();
                BlockEntity blockEntity = client.level.getBlockEntity(pos);
                if (blockEntity instanceof Container
                        && ContainerCache.shouldRequest(pos)
                        && ClientPlayNetworking.canSend(ContainerRequestPayload.TYPE)) {
                    ClientPlayNetworking.send(new ContainerRequestPayload(pos,
                            dev.suiyun.islet.config.IsletConfig.get().containerMode == 2));
                }
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "hud"), (graphics, tickCounter) -> {
            if (IsletConfig.get().enabled) {
                IsletRenderer.render(graphics);
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            // 聊天栏 /islet 直接打开设置页，不必绕 Mod Menu
            dispatcher.register(ClientCommandManager.literal("islet")
                    .executes(ctx -> {
                        Minecraft minecraft = Minecraft.getInstance();
                        // 延迟一 tick：否则会被 ChatScreen 关闭时的 setScreen(null) 覆盖
                        minecraft.execute(() -> minecraft.setScreen(
                                new dev.suiyun.islet.config.IsletConfigScreen(null)));
                        return 1;
                    }));
            dispatcher.register(ClientCommandManager.literal("isletdebug")
                        .executes(ctx -> {
                            Minecraft mc = Minecraft.getInstance();
                            net.minecraft.world.phys.HitResult hit = mc.hitResult;
                            dev.suiyun.islet.render.LookTarget t = dev.suiyun.islet.render.LookTarget.capture(mc);
                            String msg = "hit=" + (hit == null ? "null" : hit.getClass().getSimpleName() + "/" + hit.getType())
                                    + " target=" + (t == null ? "null" : t.title.getString());
                            LOGGER.info("[isletdebug] {}", msg);
                            ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal("[islet] " + msg));
                            return 1;
                        })
                        .then(ClientCommandManager.literal("bgm")
                                .then(ClientCommandManager.argument("key",
                                                com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .executes(ctx -> {
                                            String raw = com.mojang.brigadier.arguments.StringArgumentType
                                                    .getString(ctx, "key");
                                            if ("off".equalsIgnoreCase(raw)) {
                                                dev.suiyun.islet.music.MusicWatcher.clearForce();
                                                ctx.getSource().sendFeedback(net.minecraft.network.chat.Component
                                                        .literal("[islet] forced BGM cleared"));
                                            } else {
                                                String key = raw.contains(".") ? raw : "music." + raw;
                                                dev.suiyun.islet.music.MusicWatcher.forceKey(key);
                                                ctx.getSource().sendFeedback(net.minecraft.network.chat.Component
                                                        .literal("[islet] forced BGM = " + key));
                                            }
                                            return 1;
                                        }))));
        });

        ExternalMusicWatcher.ensureStarted();

        NotificationHooks.register();

        LOGGER.info("Islet initialized");
    }

    /** 只在当前绑定还等于老版本默认键时才清空，避免覆盖玩家自己设的键。 */
    private static void clearLegacyDefault(KeyMapping mapping, String legacyKey) {
        if (legacyKey.equals(mapping.saveString())) {
            mapping.setKey(InputConstants.UNKNOWN);
        }
    }
}
