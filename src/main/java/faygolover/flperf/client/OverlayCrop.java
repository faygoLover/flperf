package faygolover.flperf.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Карта обрезанных без потери качества 2D-оверлеев (assets/flperf/flperf_crops.json из flperf_atlas).
 * Пересчитывает экранные координаты и UV при отрисовке, чтобы обрезанная текстура ложилась пиксель в пиксель.
 */
public final class OverlayCrop {
    private OverlayCrop() {}

    private static final Logger LOG = LoggerFactory.getLogger("flperf");
    private static final ResourceLocation MANIFEST = new ResourceLocation("flperf", "flperf_crops.json");
    private static volatile Map<ResourceLocation, Crop> CROPS = Map.of();

    public record Crop(float cu0, float cv0, float cu1, float cv1) {
        public float cw() { return cu1 - cu0; }
        public float ch() { return cv1 - cv0; }
    }

    public static Crop get(ResourceLocation loc) {
        return loc != null ? CROPS.get(loc) : null;
    }

    public static void reload(ResourceManager rm) {
        Optional<Resource> res = rm.getResource(MANIFEST);
        if (res.isEmpty()) {
            CROPS = Map.of();
            return;
        }
        Map<ResourceLocation, Crop> map = new HashMap<>();
        try (Reader r = res.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                JsonArray a = e.getValue().getAsJsonArray();
                if (a.size() != 6) continue;
                float ow = a.get(0).getAsFloat();
                float oh = a.get(1).getAsFloat();
                float cx = a.get(2).getAsFloat();
                float cy = a.get(3).getAsFloat();
                float cw = a.get(4).getAsFloat();
                float ch = a.get(5).getAsFloat();
                if (ow <= 0 || oh <= 0 || cw <= 0 || ch <= 0) continue;
                ResourceLocation rl = ResourceLocation.tryParse(e.getKey());
                if (rl != null) map.put(rl, new Crop(cx / ow, cy / oh, (cx + cw) / ow, (cy + ch) / oh));
            }
            CROPS = map;
            LOG.info("[flperf] overlay_crop: загружено {} обрезанных оверлеев", map.size());
        } catch (Exception ex) {
            LOG.warn("[flperf] overlay_crop: ошибка чтения {}", MANIFEST, ex);
            CROPS = Map.of();
        }
    }

    /**
     * Пересчитывает прямоугольник отрисовки и UV в {@code out[0..7]} = [nx1, nx2, ny1, ny2, nMinU, nMaxU, nMinV, nMaxV].
     * Возвращает: 1 = пересчитано, 0 = не трогать (тайлинг/вне [0,1]), -1 = область полностью пустая (можно не рисовать).
     */
    public static int remap(Crop c, float x1, float x2, float y1, float y2,
                            float minU, float maxU, float minV, float maxV, float[] out) {
        if (minU < -0.001f || maxU > 1.001f || minV < -0.001f || maxV > 1.001f) return 0;
        float du = maxU - minU;
        float dv = maxV - minV;
        if (du <= 1e-6f || dv <= 1e-6f) return 0;

        float iu0 = Math.max(minU, c.cu0);
        float iu1 = Math.min(maxU, c.cu1);
        float iv0 = Math.max(minV, c.cv0);
        float iv1 = Math.min(maxV, c.cv1);
        if (iu1 <= iu0 || iv1 <= iv0) return -1;

        float dx = x2 - x1;
        float dy = y2 - y1;
        out[0] = x1 + dx * ((iu0 - minU) / du);
        out[1] = x1 + dx * ((iu1 - minU) / du);
        out[2] = y1 + dy * ((iv0 - minV) / dv);
        out[3] = y1 + dy * ((iv1 - minV) / dv);
        out[4] = (iu0 - c.cu0) / c.cw();
        out[5] = (iu1 - c.cu0) / c.cw();
        out[6] = (iv0 - c.cv0) / c.ch();
        out[7] = (iv1 - c.cv0) / c.ch();
        return 1;
    }
}
