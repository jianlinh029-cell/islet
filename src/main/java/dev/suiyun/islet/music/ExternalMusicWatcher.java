package dev.suiyun.islet.music;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import dev.suiyun.islet.config.IsletConfig;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 外接平台音乐：读取系统正在播放的媒体会话（网易云 / QQ 音乐 / Spotify 等）。
 * <ul>
 *   <li>Windows：PowerShell + WinRT SMTC；SMTC 没有任何 Playing 会话时，退化为读常见播放器进程的主窗口标题</li>
 *   <li>Linux：playerctl（MPRIS）；没有 playerctl 时退化为读 config/islet-media.json</li>
 *   <li>轮询在独立守护线程里跑，2 秒一次，不阻塞渲染线程</li>
 * </ul>
 * Islet 只负责显示，播放控制仍由外部播放器自己负责；胶囊调度顺序为 唱片机 &gt; 外接平台 &gt; 游戏 BGM。
 */
public final class ExternalMusicWatcher {

    private static final Logger LOGGER = LoggerFactory.getLogger("islet-music");
    private static final Gson GSON = new Gson();
    private static final Path MEDIA_JSON = FabricLoader.getInstance().getConfigDir().resolve("islet-media.json");

    /** PowerShell 脚本：优先 WinRT SMTC；拿不到就读播放器主窗口标题。输出 status|title|artist|sourceApp。 */
    private static final String PS_SCRIPT = """
            [Console]::OutputEncoding=[System.Text.Encoding]::UTF8;
            Add-Type -AssemblyName System.Runtime.WindowsRuntime;
            $asTask=([System.WindowsRuntimeSystemExtensions].GetMethods()|Where-Object{$_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'})[0];
            function Await($t,$rt){$x=$asTask.MakeGenericMethod($rt);$n=$x.Invoke($null,@($t));$n.Wait(-1)|Out-Null;$n.Result};
            $done=$false;
            try{
              [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]|Out-Null;
              $mgr=Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]);
              $s=$null;
              foreach($x in $mgr.GetSessions()){ try { if($x.GetPlaybackInfo().PlaybackStatus.ToString() -eq 'Playing'){ $s=$x; break } } catch {} }
              if($s -ne $null){$p=Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]);$i=$s.GetPlaybackInfo();if($p.Title){Write-Output ("{0}|{1}|{2}|{3}" -f $i.PlaybackStatus,$p.Title,$p.Artist,$s.SourceAppUserModelId);$done=$true}}
            }catch{};
            if(-not $done){
              $names='cloudmusic','QQMusic','spotify','KuGou','kwmusic';
              foreach($n in $names){
                $ps=Get-Process -Name $n -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle } | Select-Object -First 1;
                if($ps -ne $null){
                  $t=($ps.MainWindowTitle -split ' - ')[0].Trim();
                  if($t -ne '' -and $t -ne '网易云音乐' -and $t -ne 'QQ音乐' -and $t -ne '酷狗音乐' -and $t -ne '酷我音乐'){Write-Output ("Playing|{0}||{1}" -f $t,$ps.Name);$done=$true;break}
                }
              }
            }
            """;

    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "islet-external-music");
        thread.setDaemon(true);
        return thread;
    });

    private static final AtomicBoolean STARTED = new AtomicBoolean(false);

    private static volatile boolean playing = false;
    private static volatile String title = "";
    private static volatile String artist = "";
    private static volatile String source = "";

    private ExternalMusicWatcher() {
    }

    public static void ensureStarted() {
        if (!STARTED.compareAndSet(false, true)) {
            return;
        }
        SCHEDULER.scheduleWithFixedDelay(() -> {
            try {
                pollOnce();
            } catch (Throwable e) {
                LOGGER.debug("[islet-music] poll failed", e);
            }
        }, 0, 2, TimeUnit.SECONDS);
    }

    public static boolean isPlaying() {
        return IsletConfig.get().musicEnabled && playing && !title.isEmpty();
    }

    public static String title() {
        return title;
    }

    /** 副标题只给歌手名；来源进程 ID / 路径不显示，避免顶着一长串技术串。 */
    public static String subtitle() {
        return artist;
    }

    public static String source() {
        return source;
    }

    private static void pollOnce() {
        String line = isWindows() ? pollWindows() : pollUnix();
        if (line == null) {
            line = pollMediaFile();
        }
        if (line == null || line.isBlank()) {
            if (playing) {
                LOGGER.info("[islet-music] 外部会话结束");
            }
            playing = false;
            return;
        }
        String[] parts = line.split("\\|", -1);
        String status = parts.length > 0 ? parts[0].trim() : "";
        String newTitle = parts.length > 1 ? parts[1].trim() : "";
        String newArtist = parts.length > 2 ? parts[2].trim() : "";
        String newSource = parts.length > 3 ? friendlySource(parts[3].trim()) : "";

        if (newTitle.isEmpty()) {
            playing = false;
            return;
        }
        boolean wasPlaying = playing;
        String oldTitle = title;
        playing = status.equalsIgnoreCase("Playing");
        title = newTitle;
        artist = newArtist;
        source = newSource;
        if (playing && (!wasPlaying || !oldTitle.equals(newTitle))) {
            LOGGER.info("[islet-music] 检测到外部音乐：{} / {}（{}）", newTitle, newArtist, newSource);
        }
    }

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    private static String pollWindows() {
        return runAndRead(new String[]{
                "powershell", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                "-Command", PS_SCRIPT
        });
    }

    private static String pollUnix() {
        return runAndRead(new String[]{
                "playerctl", "-a", "metadata", "--format",
                "{{status}}|{{title}}|{{artist}}|{{playerName}}"
        });
    }

    private static String runAndRead(String[] command) {
        Process process = null;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(false).start();
            if (!process.waitFor(4, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return null;
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String firstPlaying = null;
                String firstLine = null;
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty()) {
                        continue;
                    }
                    if (firstLine == null) {
                        firstLine = trimmed;
                    }
                    if (trimmed.toLowerCase().startsWith("playing")) {
                        firstPlaying = trimmed;
                        break;
                    }
                }
                return firstPlaying != null ? firstPlaying : firstLine;
            }
        } catch (IOException | InterruptedException ignored) {
            return null;
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    /** 兜底：config/islet-media.json，供无 playerctl 的环境或其他集成写入。 */
    private static String pollMediaFile() {
        if (!Files.exists(MEDIA_JSON)) {
            return null;
        }
        try {
            JsonObject json = GSON.fromJson(Files.readString(MEDIA_JSON, StandardCharsets.UTF_8), JsonObject.class);
            if (json == null) {
                return null;
            }
            String status = json.has("status") ? json.get("status").getAsString() : "Playing";
            String title = json.has("title") ? json.get("title").getAsString() : "";
            String artist = json.has("artist") ? json.get("artist").getAsString() : "";
            String source = json.has("source") ? json.get("source").getAsString() : "";
            return status + "|" + title + "|" + artist + "|" + source;
        } catch (Exception ignored) {
            return null;
        }
    }

    /** 把进程名 / AUMID 映射成看得懂的播放器名。 */
    private static String friendlySource(String raw) {
        if (raw.isEmpty()) {
            return "";
        }
        String lower = raw.toLowerCase();
        if (lower.contains("cloudmusic")) {
            return "网易云音乐";
        }
        if (lower.contains("qqmusic")) {
            return "QQ音乐";
        }
        if (lower.contains("spotify")) {
            return "Spotify";
        }
        if (lower.contains("kugou")) {
            return "酷狗音乐";
        }
        if (lower.contains("kuwo") || lower.contains("kwmusic")) {
            return "酷我音乐";
        }
        if (lower.contains("foobar")) {
            return "foobar2000";
        }
        if (lower.contains("chrome") || lower.contains("firefox") || lower.contains("msedge")) {
            return "浏览器";
        }
        int dot = raw.lastIndexOf('.');
        return dot > 0 ? raw.substring(0, dot) : raw;
    }
}
