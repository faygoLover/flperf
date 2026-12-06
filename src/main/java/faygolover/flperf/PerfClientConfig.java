package faygolover.flperf;

import net.minecraftforge.common.ForgeConfigSpec;

/** Клиентские настройки: {@code config/flperf-client.toml}. */
public final class PerfClientConfig {
    private PerfClientConfig() {}

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue VERTICAL_SCALE;
    public static final ForgeConfigSpec.DoubleValue SIDE_SCALE;
    public static final ForgeConfigSpec.BooleanValue AFFECT_ENTITIES;
    public static final ForgeConfigSpec.IntValue HOVERED_FPS;
    public static final ForgeConfigSpec.IntValue UNFOCUSED_FPS;
    public static final ForgeConfigSpec.DoubleValue UNFOCUSED_VOLUME;
    public static final ForgeConfigSpec.IntValue TEXTURE_GC_MINUTES;
    public static final ForgeConfigSpec.IntValue TEXTURE_GC_MAX_PER_TICK;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Дальность прорисовки эллипсом (distance). 1.0 — как обычно; 2.0 по вертикали — секции выше и ниже видно",
                "на половину дальности; 1.1 по бокам — слева и справа на 10% меньше.").push("distance");
        VERTICAL_SCALE = b.defineInRange("vertical_scale", 2.0, 0.5, 10.0);
        SIDE_SCALE = b.defineInRange("side_scale", 1.1, 0.5, 3.0);
        AFFECT_ENTITIES = b.comment("То же для сущностей.").define("affect_entities", true);
        b.pop();
        b.comment("Игра не в фокусе (background_fps). Свёрнуто — кадры не рисуются, звук 0. Тики идут как обычно.").push("background_fps");
        HOVERED_FPS = b.comment("Кадров в секунду, когда окно не в фокусе, но мышь над ним (-1 — без ограничения).").defineInRange("hovered_fps", 60, -1, 1000);
        UNFOCUSED_FPS = b.comment("Кадров в секунду, когда окно не в фокусе (-1 — без ограничения).").defineInRange("unfocused_fps", 1, -1, 1000);
        UNFOCUSED_VOLUME = b.comment("Громкость, когда окно не в фокусе (доля от общей).").defineInRange("unfocused_volume", 0.25, 0.0, 1.0);
        b.pop();
        b.comment("Выгрузка неиспользуемых тяжёлых текстур из VRAM (texture_gc).").push("texture_gc");
        TEXTURE_GC_MINUTES = b.comment("Через сколько минут без использования выгружать текстуру (TaCZ, ChemLib, Anomaly, оверлеи).").defineInRange("timeout_minutes", 10, 1, 120);
        TEXTURE_GC_MAX_PER_TICK = b.comment("Максимум текстур, выгружаемых за одну проверку (раз в секунду), чтобы не было рывков.").defineInRange("max_per_check", 2, 1, 16);
        b.pop();
        SPEC = b.build();
    }
}
