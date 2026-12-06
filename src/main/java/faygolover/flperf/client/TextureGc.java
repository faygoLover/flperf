package faygolover.flperf.client;

import faygolover.flperf.PerfClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * LRU-очистка неиспользуемых тяжёлых SimpleTexture из TextureManager (VRAM).
 * Трогает только белый список безопасных путей и только точный класс SimpleTexture,
 * выгружая не более N текстур за раз — без статтеров.
 */
public final class TextureGc {
    private TextureGc() {}

    private static final Logger LOG = LoggerFactory.getLogger("flperf");
    private static final Map<ResourceLocation, Long> LAST_USED = new HashMap<>();
    private static int tickCounter;
    private static int totalReleased;

    public static boolean isEligible(ResourceLocation loc) {
        if (loc == null) return false;
        String ns = loc.getNamespace();
        String path = loc.getPath();
        return switch (ns) {
            case "tacz", "daffas_arsenal", "lradd" -> path.startsWith("textures/");
            case "chemlib" -> path.startsWith("textures/gui/");
            case "anomaly_rephased" -> path.startsWith("textures/entities/");
            case "butchery", "zombie_extreme" -> path.startsWith("textures/screens/");
            case "superbwarfare" -> path.startsWith("textures/overlay/") || path.startsWith("textures/crosshair/");
            case "zerocontact" -> path.startsWith("textures/models/");
            case "delta_wt" -> path.startsWith("textures/melee/");
            default -> false;
        };
    }

    /** Вызывается на потоке отрисовки при _bind / getTexture. */
    public static void touch(ResourceLocation loc) {
        if (isEligible(loc)) {
            LAST_USED.put(loc, System.currentTimeMillis());
        }
    }

    public static void clear() {
        LAST_USED.clear();
    }

    /** Вызывается раз в тик клиента на RenderThread. */
    public static void tick(Map<ResourceLocation, AbstractTexture> byPath) {
        if (++tickCounter < 20) return;
        tickCounter = 0;
        if (LAST_USED.isEmpty()) return;

        long timeoutMs = PerfClientConfig.TEXTURE_GC_MINUTES.get() * 60_000L;
        int limit = PerfClientConfig.TEXTURE_GC_MAX_PER_TICK.get();
        long now = System.currentTimeMillis();

        List<ResourceLocation> toRelease = null;
        Iterator<Map.Entry<ResourceLocation, Long>> it = LAST_USED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ResourceLocation, Long> e = it.next();
            if (now - e.getValue() < timeoutMs) continue;
            ResourceLocation loc = e.getKey();
            AbstractTexture tex = byPath.get(loc);
            if (tex == null) {
                it.remove();
                continue;
            }
            if (tex.getClass() != SimpleTexture.class) {
                it.remove();
                continue;
            }
            if (toRelease == null) toRelease = new ArrayList<>(limit);
            toRelease.add(loc);
            it.remove();
            if (toRelease.size() >= limit) break;
        }

        if (toRelease != null && !toRelease.isEmpty()) {
            TextureManager tm = Minecraft.getInstance().getTextureManager();
            for (ResourceLocation loc : toRelease) {
                tm.release(loc);
            }
            totalReleased += toRelease.size();
            if (totalReleased == toRelease.size() || totalReleased % 20 == 0) {
                LOG.debug("[flperf] texture_gc: выгружено {} (всего {}, отслеживается {})",
                        toRelease.size(), totalReleased, LAST_USED.size());
            }
        }
    }
}
