package dev.suiyun.islet.music;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * BGM 曲目 → 唱片物品 / 显示名。
 *
 * <p>1.21.11 的 {@code MusicManager.getCurrentMusicTranslationKey()} 给出的是 sound event 的短名
 * （{@code music.cat} 这种）。有对应唱片的曲目直接拿唱片物品当图标、拿物品名当标题；
 * 主世界 / 下界 / 末地这类没有唱片的背景曲退回音符盒图标 + 场景名。
 */
public final class MusicDiscs {

    private static final Map<String, Item> DISCS = new HashMap<>();
    private static final Map<String, String> NAME_KEYS = new HashMap<>();

    static {
        // 有唱片的曲目
        disc("music.cat", Items.MUSIC_DISC_CAT);
        disc("music.blocks", Items.MUSIC_DISC_BLOCKS);
        disc("music.chirp", Items.MUSIC_DISC_CHIRP);
        disc("music.far", Items.MUSIC_DISC_FAR);
        disc("music.mall", Items.MUSIC_DISC_MALL);
        disc("music.mellohi", Items.MUSIC_DISC_MELLOHI);
        disc("music.stal", Items.MUSIC_DISC_STAL);
        disc("music.strad", Items.MUSIC_DISC_STRAD);
        disc("music.ward", Items.MUSIC_DISC_WARD);
        disc("music.11", Items.MUSIC_DISC_11);
        disc("music.wait", Items.MUSIC_DISC_WAIT);
        disc("music.otherside", Items.MUSIC_DISC_OTHERSIDE);
        disc("music.5", Items.MUSIC_DISC_5);
        disc("music.pigstep", Items.MUSIC_DISC_PIGSTEP);
        disc("music.relic", Items.MUSIC_DISC_RELIC);
        disc("music.creator", Items.MUSIC_DISC_CREATOR);
        disc("music.creator_music_box", Items.MUSIC_DISC_CREATOR_MUSIC_BOX);
        disc("music.precipice", Items.MUSIC_DISC_PRECIPICE);
        disc("music.tears", Items.MUSIC_DISC_TEARS);
        disc("music.lava_chicken", Items.MUSIC_DISC_LAVA_CHICKEN);

        // 没有唱片的背景曲：只给场景名
        name("music.game", "islet.bgm.game");
        name("music.creative", "islet.bgm.creative");
        name("music.menu", "islet.bgm.menu");
        name("music.end", "islet.bgm.end");
        name("music.nether", "islet.bgm.nether");
        name("music.dragon", "islet.bgm.dragon");
        name("music.underwater", "islet.bgm.underwater");
        name("music.swamp", "islet.bgm.swamp");
        name("music.jungle", "islet.bgm.jungle");
        name("music.credits", "islet.bgm.credits");
    }

    private MusicDiscs() {
    }

    private static void disc(String key, Item item) {
        DISCS.put(key, item);
    }

    private static void name(String key, String translationKey) {
        NAME_KEYS.put(key, translationKey);
    }

    private static String normalize(String key) {
        if (key == null) {
            return null;
        }
        return key.startsWith("minecraft:") ? key.substring("minecraft:".length()) : key;
    }

    /** 曲目对应的图标：有唱片就给该唱片，没有就给音符盒，空 key 给空栈。 */
    public static ItemStack icon(String key) {
        String clean = normalize(key);
        if (clean == null || clean.isBlank()) {
            return ItemStack.EMPTY;
        }
        Item item = DISCS.get(clean);
        return item == null ? new ItemStack(Items.NOTE_BLOCK) : new ItemStack(item);
    }

    /** 是否有对应唱片（决定图标要不要转）。 */
    public static boolean hasDisc(String key) {
        String clean = normalize(key);
        return clean != null && DISCS.containsKey(clean);
    }

    /** 标题：唱片曲目用原版唱片曲名（C418 - cat 这类），背景曲用场景名。 */
    public static Component title(String key) {
        String clean = normalize(key);
        if (clean == null || clean.isBlank()) {
            return Component.empty();
        }
        Item item = DISCS.get(clean);
        if (item != null) {
            String song = clean.startsWith("music.") ? clean.substring("music.".length()) : clean;
            return Component.translatable("jukebox_song.minecraft." + song);
        }
        String nameKey = NAME_KEYS.get(clean);
        if (nameKey != null) {
            return Component.translatable(nameKey);
        }
        return Component.literal(clean);
    }
}
