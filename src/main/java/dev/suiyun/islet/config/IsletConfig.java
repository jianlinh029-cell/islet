package dev.suiyun.islet.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 极简配置：先落盘 JSON，后续接 YACL / Mod Menu 配置页。
 */
public final class IsletConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("islet.json");

    private static IsletConfig instance = new IsletConfig();

    public boolean enabled = true;
    public int offsetX = 0;
    public int offsetY = 10;
    public float scale = 0.9f;
    public float opacity = 0.86f;
    public int radius = 12;
    /** 0 = 透明，1 = 磨砂玻璃，2 = 原生纯黑。 */
    public int backgroundStyle = 1;
    /** idle 态是否显示游戏帧率。 */
    public boolean idleShowFps = true;
    /** 时间显示：0 关，1 游戏时间，2 现实时间，3 游戏 + 现实。 */
    public int timeMode = 1;
    public boolean showBlockId = true;
    public boolean showHardness = true;
    public boolean showEntityHealth = true;
    /** 0 = 不显示容器内容，1 = 单箱，2 = 双箱合并（54 格）。 */
    public int containerMode = 2;
    /** 胶囊最大宽度（虚拟像素），超出时自动降 scale。 */
    public int maxWidth = 340;
    /** 通知层总开关（成就 / 聊天 / 耐久 / 药水）。 */
    public boolean notificationsEnabled = true;
    /** 是否把系统消息也当通知（默认关，避免命令回显刷屏）。 */
    public boolean notifyGameMessages = false;
    /** 背景音乐总开关：游戏 BGM / 唱片机 / 外接平台，一个开关统一管。 */
    public boolean musicEnabled = true;
    /** 胶囊右侧常驻天气图标（晴 / 雨 / 雪 / 雷雨）。 */
    public boolean showWeather = true;
    /** 0.8.5 一次性迁移：把老版本默认的 I / O 热键清空，只跑一次。 */
    public boolean keyDefaultsCleared = false;

    public static IsletConfig get() {
        return instance;
    }

    /** 从模组元数据读版本号，避免每版手改界面文案。 */
    public static String modVersion() {
        return FabricLoader.getInstance().getModContainer("islet")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
    }

    /** 应用三档预设；紧凑 / 标准 / 舒展。 */
    /** 当前预设名：compact / standard / wide。 */
    public String preset = "standard";

    public void applyPreset(String preset) {
        this.preset = preset;
        switch (preset) {
            case "compact" -> {
                scale = 0.75f;
                maxWidth = 280;
                opacity = 0.8f;
                radius = 10;
            }
            case "wide" -> {
                scale = 1.15f;
                maxWidth = 420;
                opacity = 0.9f;
                radius = 16;
            }
            default -> {
                scale = 0.9f;
                maxWidth = 320;
                opacity = 0.86f;
                radius = 12;
            }
        }
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            save();
            return;
        }
        try {
            String json = Files.readString(PATH);
            IsletConfig loaded = GSON.fromJson(json, IsletConfig.class);
            if (loaded != null) {
                instance = loaded;
            }
        } catch (Exception ignored) {
            // 配置损坏时不阻塞启动，回退默认值。
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(instance));
        } catch (IOException ignored) {
        }
    }
}
