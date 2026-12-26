package meknuc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 读取由编辑器写入 jar 的机器参数覆盖：
 * 1) 布局模块上的 capacity：assets/meknuc/mekgui/layout/<machineId>.json
 * 2) 旧版机器参数文件：assets/meknuc/mekgui/machine/<machineId>.json 的 energyCapacity
 */
public final class MeknucMachineSettings {
    private static final Pattern ENERGY_CAPACITY = Pattern.compile("\"energyCapacity\"\\s*:\\s*(\\d+)");
    private static final Map<String, JsonObject> LAYOUTS = new HashMap<>();

    private MeknucMachineSettings() {
    }

    /** 内部能量缓存量（FE）：优先读取布局里 energy 贴图模块的 capacity，其次机器 JSON，最后默认值。 */
    public static long energyCapacity(String machineId, long defaultValue) {
        long fromLayout = moduleCapacity(machineId, "energy", "");
        if (fromLayout > 0L) {
            return fromLayout;
        }
        return machineFileEnergyCapacity(machineId, defaultValue);
    }

    /**
     * 读取布局中对应内部缓存贴图模块设置的缓存量。
     *
     * @param kind    chemical / gas / fluid / item
     * @param binding 模块绑定通道，例如 input:0、output:1
     */
    public static long bufferCapacity(String machineId, String kind, String binding, long defaultValue) {
        long value = moduleCapacity(machineId, kind, binding);
        return value > 0L ? value : defaultValue;
    }

    private static long moduleCapacity(String machineId, String kind, String binding) {
        JsonObject layout = layout(machineId);
        if (layout == null) {
            return 0L;
        }
        JsonElement modulesEl = layout.get("modules");
        if (modulesEl == null || !modulesEl.isJsonArray()) {
            return 0L;
        }
        JsonArray modules = modulesEl.getAsJsonArray();
        for (JsonElement element : modules) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject module = element.getAsJsonObject();
            String type = getString(module, "type", "");
            if (!typeMatches(kind, type)) {
                continue;
            }
            String moduleBinding = getString(module, "binding", "");
            if (!"energy".equals(kind) && !binding.isEmpty() && !binding.equals(moduleBinding)) {
                continue;
            }
            if (module.has("capacity") && module.get("capacity").isJsonPrimitive()) {
                try {
                    long capacity = module.get("capacity").getAsLong();
                    if (capacity > 0L) {
                        return capacity;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return 0L;
    }

    private static boolean typeMatches(String kind, String type) {
        if ("energy".equals(kind)) {
            return "energy".equals(type);
        }
        if ("chemical".equals(kind) || "gas".equals(kind)) {
            return type.equals("buffer_chemical") || type.equals("chemical")
                  || type.equals("buffer_gas") || type.equals("gas")
                  || type.equals("infusion") || type.equals("buffer_infusion");
        }
        if ("fluid".equals(kind)) {
            return type.equals("buffer_fluid") || type.equals("fluid");
        }
        if ("item".equals(kind)) {
            return type.equals("buffer") || type.equals("buffer_item") || type.equals("item");
        }
        return false;
    }

    private static JsonObject layout(String machineId) {
        if (LAYOUTS.containsKey(machineId)) {
            return LAYOUTS.get(machineId);
        }
        JsonObject parsed = null;
        String resource = "assets/meknuc/mekgui/layout/" + machineId + ".json";
        try (InputStream in = classLoader().getResourceAsStream(resource)) {
            if (in != null) {
                JsonElement root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                if (root.isJsonObject()) {
                    parsed = root.getAsJsonObject();
                }
            }
        } catch (Exception ignored) {
        }
        LAYOUTS.put(machineId, parsed);
        return parsed;
    }

    private static String getString(JsonObject object, String key, String defaultValue) {
        try {
            if (object.has(key) && object.get(key).isJsonPrimitive()) {
                return object.get(key).getAsString();
            }
        } catch (Exception ignored) {
        }
        return defaultValue;
    }

    private static long machineFileEnergyCapacity(String machineId, long defaultValue) {
        String resource = "assets/meknuc/mekgui/machine/" + machineId + ".json";
        try (InputStream in = classLoader().getResourceAsStream(resource)) {
            if (in == null) {
                return defaultValue;
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Matcher matcher = ENERGY_CAPACITY.matcher(text);
            if (matcher.find()) {
                long value = Long.parseLong(matcher.group(1));
                if (value >= 1L) {
                    return value;
                }
            }
        } catch (Exception ignored) {
        }
        return defaultValue;
    }

    private static ClassLoader classLoader() {
        ClassLoader loader = MeknucMachineSettings.class.getClassLoader();
        return loader != null ? loader : ClassLoader.getSystemClassLoader();
    }
}
