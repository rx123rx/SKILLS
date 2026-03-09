import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;

/**
 * 智能 GDT SDK 广告数据提取器
 *
 * 支持多版本 SDK，自动检测类名变化和混淆情况
 * 使用多种策略组合，最大化提取成功率
 *
 * 特性：
 * - 自动检测 SDK 版本
 * - 支持类名混淆
 * - 多策略回退机制
 * - 自动缓存成功路径
 * - 深度反射检测
 */
public class SmartGDTAdDataExtractor {

    // 缓存成功的提取路径
    private static final Map<String, ExtractionResult> EXTRACTION_CACHE = new ConcurrentHashMap<>();

    // 日志开关
    private static boolean DEBUG = false;

    /**
     * 提取广告数据（主入口）
     *
     * 自动使用多种策略提取，按优先级顺序尝试
     *
     * @param adInstance 广告实例
     * @return 广告 JSON 数据，失败返回 null
     */
    public static JSONObject getAdData(Object adInstance) {
        if (adInstance == null) {
            log("广告实例为空");
            return null;
        }

        String className = adInstance.getClass().getName();
        log("开始提取广告数据: " + className);

        // 检查缓存
        ExtractionResult cached = EXTRACTION_CACHE.get(className);
        if (cached != null && cached.path != null) {
            log("使用缓存路径: " + cached.path);
            return extractByPath(adInstance, cached.path);
        }

        // 策略 1: 使用已知版本映射
        JSONObject data = getByKnownMapping(adInstance);
        if (data != null) {
            log("策略 1 成功: 已知版本映射");
            return data;
        }

        // 策略 2: 通过方法获取
        data = getJsonDataViaMethod(adInstance);
        if (data != null) {
            log("策略 2 成功: 方法访问");
            cacheResult(className, "method", data);
            return data;
        }

        // 策略 3: 通过接口检测
        Object dataObject = findDataObjectByInterface(adInstance);
        if (dataObject != null) {
            data = findJsonDataField(dataObject);
            if (data != null) {
                log("策略 3 成功: 接口检测");
                cacheResult(className, "interface", data);
                return data;
            }
        }

        // 策略 4: 类型模式匹配
        data = findJsonDataField(adInstance);
        if (data != null) {
            log("策略 4 成功: 类型模式匹配");
            cacheResult(className, "pattern", data);
            return data;
        }

        // 策略 5: 深度反射
        data = deepIntrospectAndExtract(adInstance);
        if (data != null) {
            log("策略 5 成功: 深度反射");
            cacheResult(className, "deep_introspection", data);
            return data;
        }

        log("所有策略均失败");
        return null;
    }

    /**
     * 策略 1: 使用已知版本映射
     */
    private static JSONObject getByKnownMapping(Object adInstance) {
        String className = adInstance.getClass().getName();

        // 检测可能的 SDK 版本
        String version = inferSDKVersion(className);
        log("检测到可能的版本: " + version);

        // 获取该版本的已知映射
        List<String> mappings = getKnownMappings(version);

        for (String mapping : mappings) {
            try {
                JSONObject data = extractByPath(adInstance, mapping);
                if (data != null && isValidAdJson(data)) {
                    log("成功使用映射: " + mapping);
                    cacheResult(className, mapping, data);
                    return data;
                }
            } catch (Exception e) {
                log("映射失败: " + mapping + " - " + e.getMessage());
            }
        }

        return null;
    }

    /**
     * 推断 SDK 版本
     */
    private static String inferSDKVersion(String className) {
        // 根据类名特征推断版本
        if (className.contains("4.670")) return "4.670";
        if (className.contains("4.680")) return "4.680";
        if (className.contains("4.690")) return "4.690";
        if (className.contains("4.700")) return "4.700";
        if (className.contains("5.0")) return "5.0";

        // 检查是否使用混淆
        if (className.matches(".*\\.plugin\\.[a-z]$")) {
            return "4.680_obfuscated";
        }

        return "unknown";
    }

    /**
     * 获取已知版本的映射路径
     */
    private static List<String> getKnownMappings(String version) {
        List<String> mappings = new ArrayList<>();

        switch (version) {
            case "4.670":
                // 未混淆版本
                mappings.add("ze.m.m");           // 激励视频
                mappings.add("f60.x.m");          // 插屏
                mappings.add("oe.B.m");           // 全屏插屏
                mappings.add("c20.a.t.m");        // 开屏
                break;

            case "4.680":
            case "4.680_obfuscated":
                // 混淆版本 - 单字母类名
                mappings.add("a.b.c");            // ze.m.m → a.b.c
                mappings.add("d.e.f");            // f60.x.m → d.e.f
                mappings.add("g.h.i");            // oe.B.m → g.h.i
                mappings.add("j.k.l.m");          // c20.a.t.m → j.k.l.m
                break;

            case "5.0":
                // 重构版本 - 使用语义化命名
                mappings.add("impl.data.jsonData");
                mappings.add("impl.adData.data");
                break;

            default:
                // 通用尝试 - 常见的字段名
                mappings.add("m.m");              // 最常见
                mappings.add("data.m");            // data 字段
                mappings.add("adData.m");         // adData 字段
                mappings.add("json");              // 直接 json 字段
                break;
        }

        return mappings;
    }

    /**
     * 策略 2: 通过方法获取 JSON 数据
     */
    private static JSONObject getJsonDataViaMethod(Object adInstance) {
        String[] methodNames = {
            "getJsonData",
            "getAdData",
            "getData",
            "toJSON",
            "getOriginalJson",
            "getJSONObject",
            "getM",
            "M"
        };

        Class<?> clazz = adInstance.getClass();

        for (String methodName : methodNames) {
            try {
                Method method = findMethod(clazz, methodName);
                if (method != null) {
                    method.setAccessible(true);
                    Object result = method.invoke(adInstance);

                    if (result instanceof JSONObject) {
                        JSONObject json = (JSONObject) result;
                        if (isValidAdJson(json)) {
                            log("成功通过方法获取: " + methodName);
                            return json;
                        }
                    }
                }
            } catch (Exception e) {
                log("方法访问失败: " + methodName + " - " + e.getMessage());
            }
        }

        return null;
    }

    /**
     * 查找方法（包括父类）
     */
    private static Method findMethod(Class<?> clazz, String methodName) {
        Class<?> current = clazz;

        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredMethod(methodName);
            } catch (NoSuchMethodException e) {
                current = current.getSuperclass();
            }
        }

        return null;
    }

    /**
     * 策略 3: 通过接口检测数据对象
     */
    private static Object findDataObjectByInterface(Object adInstance) {
        Class<?> clazz = adInstance.getClass();
        Field[] fields = getAllFields(clazz);

        for (Field field : fields) {
            try {
                field.setAccessible(true);
                Object value = field.get(adInstance);

                if (value != null) {
                    Class<?> valueClass = value.getClass();

                    // 检查是否实现广告数据相关接口
                    if (implementsInterface(valueClass, "AdData") ||
                        implementsInterface(valueClass, "IData") ||
                        implementsInterface(valueClass, "IDataInterface") ||
                        valueClass.getSimpleName().toLowerCase().contains("data")) {

                        log("找到数据对象: " + valueClass.getName());
                        return value;
                    }
                }
            } catch (Exception e) {
                // 继续检查下一个字段
            }
        }

        return null;
    }

    /**
     * 检查类是否实现指定接口
     */
    private static boolean implementsInterface(Class<?> clazz, String interfaceName) {
        Class<?>[] interfaces = clazz.getInterfaces();

        for (Class<?> iface : interfaces) {
            if (iface.getSimpleName().contains(interfaceName)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 策略 4: 通过类型模式匹配查找 JSON 字段
     */
    private static JSONObject findJsonDataField(Object adInstance) {
        Class<?> clazz = adInstance.getClass();
        Field[] fields = getAllFields(clazz);

        for (Field field : fields) {
            try {
                field.setAccessible(true);

                // 查找 JSONObject 类型的字段
                if (field.getType() == JSONObject.class) {
                    Object value = field.get(adInstance);

                    if (value instanceof JSONObject) {
                        JSONObject json = (JSONObject) value;

                        // 验证是否为有效的广告数据
                        if (isValidAdJson(json)) {
                            log("找到 JSON 字段: " + field.getName());
                            return json;
                        }
                    }
                }
            } catch (Exception e) {
                // 继续检查下一个字段
            }
        }

        return null;
    }

    /**
     * 策略 5: 深度反射检测
     */
    private static JSONObject deepIntrospectAndExtract(Object adInstance) {
        log("开始深度反射检测...");

        // 获取所有字段（包括继承的）
        Map<String, Object> allFields = getAllFieldsRecursively(adInstance, 0, 3);

        log("找到 " + allFields.size() + " 个字段");

        // 查找 JSONObject 类型的字段
        for (Map.Entry<String, Object> entry : allFields.entrySet()) {
            if (entry.getValue() instanceof JSONObject) {
                JSONObject json = (JSONObject) entry.getValue();

                if (isValidAdJson(json)) {
                    log("深度反射找到: " + entry.getKey());
                    return json;
                }
            }
        }

        // 深度检测：递归检查对象字段
        for (Map.Entry<String, Object> entry : allFields.entrySet()) {
            Object value = entry.getValue();

            if (value != null &&
                value != adInstance &&
                !value.getClass().isPrimitive() &&
                !(value instanceof String) &&
                !(value instanceof Number)) {

                JSONObject json = deepIntrospectAndExtract(value);
                if (json != null) {
                    log("深度递归找到: " + entry.getKey());
                    return json;
                }
            }
        }

        return null;
    }

    /**
     * 递归获取所有字段
     */
    private static Map<String, Object> getAllFieldsRecursively(Object obj, int depth, int maxDepth) {
        Map<String, Object> result = new HashMap<>();

        if (obj == null || depth >= maxDepth) {
            return result;
        }

        Set<String> visited = new HashSet<>();
        getAllFieldsRecursivelyHelper(obj.getClass(), obj, result, visited, depth, maxDepth);

        return result;
    }

    private static void getAllFieldsRecursivelyHelper(
            Class<?> clazz, Object obj, Map<String, Object> result,
            Set<String> visited, int depth, int maxDepth) {

        if (clazz == null || clazz == Object.class || depth >= maxDepth) {
            return;
        }

        String className = clazz.getName();
        if (visited.contains(className)) {
            return;
        }
        visited.add(className);

        // 获取声明的字段
        Field[] fields = clazz.getDeclaredFields();

        for (Field field : fields) {
            try {
                field.setAccessible(true);
                Object value = field.get(obj);
                result.put(className + "." + field.getName(), value);
            } catch (Exception e) {
                // 忽略无法访问的字段
            }
        }

        // 递归到父类
        getAllFieldsRecursivelyHelper(
            clazz.getSuperclass(), obj, result, visited, depth + 1, maxDepth
        );
    }

    /**
     * 使用路径提取数据
     * 路径格式: "field1.field2.field3"
     */
    private static JSONObject extractByPath(Object instance, String path) throws Exception {
        if (path == null || path.isEmpty()) {
            return null;
        }

        String[] parts = path.split("\\.");
        Object current = instance;

        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];

            // 尝试作为字段访问
            try {
                Field field = findField(current.getClass(), part);
                if (field != null) {
                    field.setAccessible(true);
                    current = field.get(current);
                } else {
                    throw new NoSuchFieldException(part);
                }
            } catch (NoSuchFieldException e) {
                // 尝试作为方法访问
                try {
                    Method method = findMethod(current.getClass(), part);
                    if (method != null) {
                        method.setAccessible(true);
                        current = method.invoke(current);
                    } else {
                        throw new NoSuchMethodException(part);
                    }
                } catch (NoSuchMethodException e2) {
                    throw new Exception("无法找到: " + part);
                }
            }

            // 如果中间结果为 null，且不是最后一步，则失败
            if (current == null && i < parts.length - 1) {
                return null;
            }
        }

        return (current instanceof JSONObject) ? (JSONObject) current : null;
    }

    /**
     * 查找字段（包括父类）
     */
    private static Field findField(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;

        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }

        return null;
    }

    /**
     * 获取所有字段（包括继承的）
     */
    private static Field[] getAllFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = clazz;

        while (current != null && current != Object.class) {
            fields.addAll(Arrays.asList(current.getDeclaredFields()));
            current = current.getSuperclass();
        }

        return fields.toArray(new Field[0]);
    }

    /**
     * 验证 JSON 是否为有效的广告数据
     */
    private static boolean isValidAdJson(JSONObject json) {
        if (json == null || json.length() == 0) {
            return false;
        }

        // 检查常见的广告字段
        return json.has("title") ||
               json.has("desc") ||
               json.has("img") ||
               json.has("ad_id") ||
               json.has("slot_id") ||
               json.has("video_url") ||
               json.has("ctatext");
    }

    /**
     * 缓存提取结果
     */
    private static void cacheResult(String className, String path, JSONObject data) {
        EXTRACTION_CACHE.put(className, new ExtractionResult(path, data));
    }

    /**
     * 获取基本广告信息
     */
    public static Map<String, Object> extractBasicInfo(JSONObject jsonData) {
        Map<String, Object> info = new HashMap<>();

        if (jsonData == null) {
            return info;
        }

        try {
            info.put("title", jsonData.optString("title", ""));
            info.put("description", jsonData.optString("desc", ""));
            info.put("image", jsonData.optString("img", ""));
            info.put("image2", jsonData.optString("img2", ""));
            info.put("videoUrl", jsonData.optString("video_url", ""));
            info.put("endCard", jsonData.optString("endcard", ""));
            info.put("ctaText", jsonData.optString("ctatext", ""));
            info.put("patternType", jsonData.optInt("pattern_type", 0));
        } catch (Exception e) {
            log("提取基本信息失败: " + e.getMessage());
        }

        return info;
    }

    /**
     * 打印广告信息
     */
    public static void printAdInfo(JSONObject jsonData) {
        if (jsonData == null) {
            System.out.println("广告数据为空");
            return;
        }

        Map<String, Object> info = extractBasicInfo(jsonData);

        System.out.println("========== 广告信息 ==========");
        System.out.println("标题: " + info.get("title"));
        System.out.println("描述: " + info.get("description"));
        System.out.println("主图: " + info.get("image"));
        System.out.println("副图: " + info.get("image2"));
        System.out.println("视频: " + info.get("videoUrl"));
        System.out.println("End Card: " + info.get("endCard"));
        System.out.println("CTA 文本: " + info.get("ctaText"));
        System.out.println("模式类型: " + info.get("patternType"));
        System.out.println("==============================");
    }

    /**
     * 获取缓存统计
     */
    public static Map<String, Object> getCacheStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("cached_entries", EXTRACTION_CACHE.size());
        return stats;
    }

    /**
     * 清空缓存
     */
    public static void clearCache() {
        EXTRACTION_CACHE.clear();
        log("缓存已清空");
    }

    /**
     * 设置调试模式
     */
    public static void setDebug(boolean debug) {
        DEBUG = debug;
    }

    /**
     * 日志输出
     */
    private static void log(String message) {
        if (DEBUG) {
            System.out.println("[SmartGDTAdDataExtractor] " + message);
        }
    }

    /**
     * 提取结果缓存类
     */
    private static class ExtractionResult {
        String path;
        JSONObject data;

        ExtractionResult(String path, JSONObject data) {
            this.path = path;
            this.data = data;
        }
    }
}
