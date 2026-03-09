import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationTargetException;
import java.util.*;
import org.json.JSONObject;

/**
 * GDT SDK 广告数据提取工具类
 *
 * 通过反射访问 GDT SDK 内部广告数据结构，提取原始 JSON 数据
 *
 * 注意：
 * 1. 此代码仅用于开发和测试目的
 * 2. 生产环境可能需要处理 ProGuard 混淆
 * 3. 不同 SDK 版本可能需要调整字段名
 */
public class GDTAdDataExtractor {

    /**
     * 获取激励视频广告的 JSON 数据
     *
     * 路径: ze.m → ty → s4.M
     *
     * @param adInstance 激励视频广告实例 (ze 类型)
     * @return 原始 JSONObject 数据，失败返回 null
     */
    public static JSONObject getRewardVideoData(Object adInstance) {
        try {
            // 获取 ze.m 字段
            Field mField = adInstance.getClass().getDeclaredField("m");
            mField.setAccessible(true);
            Object tyObject = mField.get(adInstance);

            // 获取 s4.M 字段
            return getS4MField(tyObject);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取插屏广告的 JSON 数据
     *
     * 路径: f60.x → ud → s4.M
     *
     * @param adInstance 插屏广告实例 (f60 类型)
     * @return 原始 JSONObject 数据，失败返回 null
     */
    public static JSONObject getInterstitialData(Object adInstance) {
        try {
            // 获取 f60.x 字段
            Field xField = adInstance.getClass().getDeclaredField("x");
            xField.setAccessible(true);
            Object udObject = xField.get(adInstance);

            // 获取 s4.M 字段
            return getS4MField(udObject);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取全屏插屏广告的 JSON 数据
     *
     * 路径: oe.B → mo → s4.M
     *
     * @param adInstance 全屏插屏广告实例 (oe 类型)
     * @return 原始 JSONObject 数据，失败返回 null
     */
    public static JSONObject getFullScreenInterstitialData(Object adInstance) {
        try {
            // 获取 oe.B 字段
            Field BField = adInstance.getClass().getDeclaredField("B");
            BField.setAccessible(true);
            Object moObject = BField.get(adInstance);

            // 获取 s4.M 字段
            return getS4MField(moObject);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取开屏广告的 JSON 数据
     *
     * 路径: c20.a → j20.b() → nw → s4.M
     *
     * @param adInstance 开屏广告实例 (c20 类型)
     * @return 原始 JSONObject 数据，失败返回 null
     */
    public static JSONObject getSplashAdData(Object adInstance) {
        try {
            // 获取 c20.a 字段
            Field aField = adInstance.getClass().getDeclaredField("a");
            aField.setAccessible(true);
            Object j20Object = aField.get(adInstance);

            // 调用 j20.b() 方法获取 nw 对象
            Method bMethod = j20Object.getClass().getDeclaredMethod("b");
            bMethod.setAccessible(true);
            Object nwObject = bMethod.invoke(j20Object);

            // 获取 s4.M 字段
            return getS4MField(nwObject);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取原生广告的 JSON 数据（单个）
     *
     * 路径: adapter.d → at → s4.M
     *
     * @param adInstance 原生广告适配器实例
     * @return 原始 JSONObject 数据，失败返回 null
     */
    public static JSONObject getNativeUnifiedAdData(Object adInstance) {
        try {
            // 获取 adapter.d 字段
            Field dField = adInstance.getClass().getDeclaredField("d");
            dField.setAccessible(true);
            Object atObject = dField.get(adInstance);

            // 获取 s4.M 字段
            return getS4MField(atObject);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取原生广告的 JSON 数据（列表）
     *
     * @param adInstance 原生广告实例
     * @return 原始 JSONObject 数据列表，失败返回空列表
     */
    public static List<JSONObject> getNativeUnifiedAdDataList(Object adInstance) {
        List<JSONObject> result = new ArrayList<>();

        try {
            // 获取加载器列表字段
            Field[] fields = adInstance.getClass().getDeclaredFields();

            for (Field field : fields) {
                field.setAccessible(true);
                Object value = field.get(adInstance);

                if (value instanceof Collection) {
                    // 遍历列表
                    for (Object item : (Collection<?>) value) {
                        JSONObject jsonData = getS4MField(item);
                        if (jsonData != null) {
                            result.add(jsonData);
                        }
                    }
                    break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return result;
    }

    /**
     * 获取 Banner 广告的 JSON 数据
     *
     * 路径: adapter → s4.M (如果是优量汇广告)
     *
     * @param adInstance Banner 广告实例
     * @return 原始 JSONObject 数据，失败返回 null
     */
    public static JSONObject getBannerAdData(Object adInstance) {
        try {
            // Banner 广告主要通过第三方适配器实现
            // 尝试从适配器中获取 s4.M
            return getS4MFieldFromAdapter(adInstance);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 获取原生广告（旧版）的 JSON 数据列表
     *
     * @param adInstance 原生广告实例
     * @return 原始 JSONObject 数据列表，失败返回空列表
     */
    public static List<JSONObject> getNativeExpressAdDataList(Object adInstance) {
        List<JSONObject> result = new ArrayList<>();

        try {
            // 尝试从适配器列表中获取数据
            return getAdDataFromExpressAdapter(adInstance);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return result;
    }

    /**
     * 智能获取广告数据（自动识别类型）
     *
     * @param adInstance 广告实例
     * @return 广告数据（JSONObject 或 List<JSONObject>），失败返回 null
     */
    public static Object getAdData(Object adInstance) {
        if (adInstance == null) {
            return null;
        }

        String className = adInstance.getClass().getName();

        try {
            // 激励视频广告
            if (className.contains("ze")) {
                return getRewardVideoData(adInstance);
            }

            // 插屏广告
            if (className.contains("f60")) {
                return getInterstitialData(adInstance);
            }

            // 全屏插屏广告
            if (className.contains("oe")) {
                return getFullScreenInterstitialData(adInstance);
            }

            // 开屏广告
            if (className.contains("c20")) {
                return getSplashAdData(adInstance);
            }

            // Banner 广告
            if (className.contains("banner")) {
                return getBannerAdData(adInstance);
            }

            // 尝试通用方法
            JSONObject jsonData = getS4MField(adInstance);
            if (jsonData != null) {
                return jsonData;
            }

            return null;

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 从 JSONObject 中提取基本广告信息
     *
     * @param jsonData 原始 JSON 数据
     * @return 包含基本信息的 Map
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
            info.put("cardShowTime", jsonData.optInt("card_show_time", 0));
        } catch (Exception e) {
            e.printStackTrace();
        }

        return info;
    }

    /**
     * 打印广告信息（用于调试）
     *
     * @param jsonData 原始 JSON 数据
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
        System.out.println("卡片展示时间: " + info.get("cardShowTime"));
        System.out.println("==============================");
    }

    /**
     * 获取内部实现对象
     *
     * @param publicInstance 公开 API 对象
     * @return 内部实现对象
     */
    public static Object getInternalImplObject(Object publicInstance) {
        try {
            // 通常内部实现在 "b" 字段
            Field bField = publicInstance.getClass().getDeclaredField("b");
            bField.setAccessible(true);
            return bField.get(publicInstance);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 通用方法：获取 s4.M 字段
     *
     * @param adDataObject 广告数据对象（继承自 s4）
     * @return 原始 JSONObject 数据
     */
    private static JSONObject getS4MField(Object adDataObject) {
        if (adDataObject == null) {
            return null;
        }

        try {
            // 获取父类 s4 的 M 字段
            Class<?> superClass = adDataObject.getClass().getSuperclass();
            while (superClass != null && !superClass.getName().equals("com.qq.e.comm.plugin.s4")) {
                superClass = superClass.getSuperclass();
            }

            if (superClass != null) {
                Field MField = superClass.getDeclaredField("M");
                MField.setAccessible(true);
                return (JSONObject) MField.get(adDataObject);
            }

            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 从第三方适配器获取 s4.M 字段
     *
     * @param adapterInstance 适配器实例
     * @return 原始 JSONObject 数据
     */
    private static JSONObject getS4MFieldFromAdapter(Object adapterInstance) {
        if (adapterInstance == null) {
            return null;
        }

        try {
            // 尝试遍历继承层次查找 M 字段
            Class<?> currentClass = adapterInstance.getClass();

            while (currentClass != null) {
                try {
                    Field mField = currentClass.getDeclaredField("M");
                    mField.setAccessible(true);
                    Object value = mField.get(adapterInstance);

                    if (value instanceof JSONObject) {
                        return (JSONObject) value;
                    }
                } catch (NoSuchFieldException e) {
                    // 继续向上查找
                }

                currentClass = currentClass.getSuperclass();
            }

            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * 从 NativeExpressAD 适配器获取数据
     *
     * @param adInstance 广告实例
     * @return 广告数据列表
     */
    private static List<JSONObject> getAdDataFromExpressAdapter(Object adInstance) {
        List<JSONObject> result = new ArrayList<>();

        try {
            // 尝试获取适配器列表
            Field[] fields = adInstance.getClass().getDeclaredFields();

            for (Field field : fields) {
                field.setAccessible(true);
                Object value = field.get(adInstance);

                if (value instanceof Collection) {
                    for (Object adapter : (Collection<?>) value) {
                        JSONObject jsonData = getS4MFieldFromAdapter(adapter);
                        if (jsonData != null) {
                            result.add(jsonData);
                        }
                    }
                    break;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return result;
    }
}
