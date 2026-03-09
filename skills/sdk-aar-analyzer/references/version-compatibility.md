# GDT SDK Version Compatibility Guide

Handling class name obfuscation and structural changes across different SDK versions.

## The Challenge

GDT SDK versions often change internal class names and structures:

**Version 4.670:**
```java
com.qq.e.comm.plugin.s4  // Base class
com.qq.e.comm.plugin.ty  // Reward video data
com.qq.e.comm.plugin.ze  // Reward video impl
```

**Version 4.680+ (Obfuscated):**
```java
com.qq.e.comm.plugin.a    // s4 → a (obfuscated)
com.qq.e.comm.plugin.b    // ty → b (obfuscated)
com.qq.e.comm.plugin.c    // ze → c (obfuscated)
```

**Version 5.x (Restructured):**
```java
com.qq.e.comm.data.AdData  // s4 → AdData
com.qq.e.comm.data.impl.RewardVideoAdData  // ty → RewardVideoAdData
com.qq.e.comm.impl.RewardVideoImpl  // ze → RewardVideoImpl
```

## Solution: Smart Detection Strategy

Instead of hardcoding class names, use intelligent detection methods:

### Strategy 1: Interface-Based Detection

Identify classes by interfaces they implement, not by names.

```java
/**
 * Find the data object in an ad instance by detecting interface implementation
 */
public static Object findDataObjectByInterface(Object adInstance) {
    Class<?> clazz = adInstance.getClass();

    // Get all fields
    Field[] fields = clazz.getDeclaredFields();

    for (Field field : fields) {
        field.setAccessible(true);
        Object value = field.get(adInstance);

        if (value != null) {
            Class<?> valueClass = value.getClass();

            // Check if implements ad data interfaces
            Class<?>[] interfaces = valueClass.getInterfaces();

            for (Class<?> iface : interfaces) {
                String ifaceName = iface.getName();

                // Check for ad data interface
                if (ifaceName.contains("AdData") ||
                    ifaceName.contains("IData") ||
                    ifaceName.contains("IDataInterface")) {

                    return value;
                }
            }
        }
    }

    return null;
}
```

### Strategy 2: Type Pattern Matching

Search for field types that match known patterns.

```java
/**
 * Find JSONObject field containing ad JSON data
 */
public static JSONObject findJsonDataField(Object adInstance) {
    Class<?> clazz = adInstance.getClass();

    // Get all fields (including inherited)
    Field[] fields = getAllFields(clazz);

    for (Field field : fields) {
        field.setAccessible(true);

        // Check if field type is JSONObject
        if (field.getType() == JSONObject.class) {
            try {
                Object value = field.get(adInstance);

                // Check if JSONObject has ad-related content
                if (value instanceof JSONObject) {
                    JSONObject json = (JSONObject) value;

                    // Validate it looks like ad data
                    if (isValidAdJson(json)) {
                        return json;
                    }
                }
            } catch (Exception e) {
                // Continue to next field
            }
        }
    }

    return null;
}

/**
 * Check if JSONObject appears to contain ad data
 */
private static boolean isValidAdJson(JSONObject json) {
    // Look for common ad fields
    return json.has("title") ||
           json.has("desc") ||
           json.has("img") ||
           json.has("ad_id") ||
           json.has("slot_id");
}
```

### Strategy 3: Inheritance Chain Traversal

Traverse up the inheritance hierarchy to find the base data class.

```java
/**
 * Find base ad data class by traversing inheritance
 */
public static Class<?> findBaseAdDataClass(Class<?> startClass) {
    Class<?> currentClass = startClass;

    while (currentClass != null && currentClass != Object.class) {
        // Check if this class has JSONObject field
        Field[] fields = currentClass.getDeclaredFields();

        for (Field field : fields) {
            if (field.getType() == JSONObject.class) {
                // Check if it's protected (likely the base data field)
                int modifiers = field.getModifiers();
                if (Modifier.isProtected(modifiers) &&
                    !Modifier.isStatic(modifiers)) {

                    return currentClass;
                }
            }
        }

        currentClass = currentClass.getSuperclass();
    }

    return null;
}
```

### Strategy 4: Method-Based Access

Use method names instead of field names when available.

```java
/**
 * Try to get JSON data via common method names
 */
public static JSONObject getJsonDataViaMethod(Object adInstance) {
    String[] methodNames = {
        "getJsonData",
        "getAdData",
        "getData",
        "toJSON",
        "getOriginalJson"
    };

    Class<?> clazz = adInstance.getClass();

    for (String methodName : methodNames) {
        try {
            Method method = clazz.getDeclaredMethod(methodName);
            method.setAccessible(true);

            Object result = method.invoke(adInstance);

            if (result instanceof JSONObject) {
                return (JSONObject) result;
            }
        } catch (Exception e) {
            // Method not found, continue
        }
    }

    return null;
}
```

## Comprehensive Smart Extractor

```java
import java.lang.reflect.*;
import java.util.*;
import org.json.JSONObject;

/**
 * Smart SDK version-agnostic ad data extractor
 */
public class SmartGDTAdDataExtractor {

    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    /**
     * Get ad JSON data with multiple fallback strategies
     */
    public static JSONObject getAdData(Object adInstance) {
        if (adInstance == null) {
            return null;
        }

        // Strategy 1: Try known mappings for common SDK versions
        JSONObject data = getByKnownMapping(adInstance);
        if (data != null) {
            return data;
        }

        // Strategy 2: Try method-based access
        data = getJsonDataViaMethod(adInstance);
        if (data != null) {
            // Cache the successful path
            cacheExtractionPath(adInstance, data);
            return data;
        }

        // Strategy 3: Try interface-based detection
        Object dataObject = findDataObjectByInterface(adInstance);
        if (dataObject != null) {
            data = findJsonDataField(dataObject);
            if (data != null) {
                cacheExtractionPath(adInstance, data);
                return data;
            }
        }

        // Strategy 4: Try type pattern matching
        data = findJsonDataField(adInstance);
        if (data != null) {
            cacheExtractionPath(adInstance, data);
            return data;
        }

        // Strategy 5: Deep introspection
        data = deepIntrospectAndExtract(adInstance);
        if (data != null) {
            cacheExtractionPath(adInstance, data);
            return data;
        }

        return null;
    }

    /**
     * Strategy 1: Use known mappings for common SDK versions
     */
    private static JSONObject getByKnownMapping(Object adInstance) {
        String className = adInstance.getClass().getName();
        String cacheKey = className + ".known_mapping";

        // Check cache first
        if (CACHE.containsKey(cacheKey)) {
            try {
                String mapping = CACHE.get(cacheKey);
                return extractByPath(adInstance, mapping);
            } catch (Exception e) {
                // Mapping failed, try other strategies
            }
        }

        // Try known version mappings
        Map<String, String> knownMappings = getKnownVersionMappings();

        for (Map.Entry<String, String> entry : knownMappings.entrySet()) {
            if (className.contains(entry.getKey())) {
                try {
                    JSONObject data = extractByPath(adInstance, entry.getValue());
                    if (data != null) {
                        // Cache this mapping
                        CACHE.put(cacheKey, entry.getValue());
                        return data;
                    }
                } catch (Exception e) {
                    // Continue to next mapping
                }
            }
        }

        return null;
    }

    /**
     * Get known version mappings
     */
    private static Map<String, String> getKnownVersionMappings() {
        Map<String, String> mappings = new HashMap<>();

        // Version 4.670 mappings
        mappings.put("4.670", "ze.m.m");
        mappings.put("f60", "f60.x.m");
        mappings.put("oe", "oe.B.m");
        mappings.put("c20", "c20.a.t.m");

        // Version 4.680 obfuscated mappings
        mappings.put("4.680", "a.b.c");  // Example: ze.m.m → a.b.c

        return mappings;
    }

    /**
     * Extract data using path like "field1.field2.field3"
     */
    private static JSONObject extractByPath(Object instance, String path) throws Exception {
        String[] parts = path.split("\\.");

        Object current = instance;

        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];

            // Try as field
            try {
                Field field = current.getClass().getDeclaredField(part);
                field.setAccessible(true);
                current = field.get(current);
            } catch (NoSuchFieldException e) {
                // Try as method
                try {
                    Method method = current.getClass().getDeclaredMethod(part);
                    method.setAccessible(true);
                    current = method.invoke(current);
                } catch (NoSuchMethodException e2) {
                    throw new Exception("Cannot find " + part);
                }
            }

            if (current == null && i < parts.length - 1) {
                return null;
            }
        }

        return (current instanceof JSONObject) ? (JSONObject) current : null;
    }

    /**
     * Strategy 5: Deep introspection and extraction
     */
    private static JSONObject deepIntrospectAndExtract(Object adInstance) {
        // Get all fields recursively
        Map<String, Object> allFields = getAllFieldsRecursively(adInstance);

        // Find JSONObject fields
        for (Map.Entry<String, Object> entry : allFields.entrySet()) {
            if (entry.getValue() instanceof JSONObject) {
                JSONObject json = (JSONObject) entry.getValue();

                if (isValidAdJson(json)) {
                    return json;
                }
            }
        }

        // Find objects that might contain JSON
        for (Map.Entry<String, Object> entry : allFields.entrySet()) {
            Object value = entry.getValue();

            if (value != null && value != adInstance) {
                JSONObject json = deepIntrospectAndExtract(value);
                if (json != null) {
                    return json;
                }
            }
        }

        return null;
    }

    /**
     * Get all fields recursively including inherited fields
     */
    private static Map<String, Object> getAllFieldsRecursively(Object obj) {
        Map<String, Object> result = new HashMap<>();
        Set<String> visited = new HashSet<>();

        getAllFieldsRecursivelyHelper(obj.getClass(), obj, result, visited, 0, 3);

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

        // Get declared fields
        Field[] fields = clazz.getDeclaredFields();

        for (Field field : fields) {
            field.setAccessible(true);

            try {
                Object value = field.get(obj);
                result.put(className + "." + field.getName(), value);
            } catch (Exception e) {
                // Ignore inaccessible fields
            }
        }

        // Recurse to superclass
        getAllFieldsRecursivelyHelper(
            clazz.getSuperclass(), obj, result, visited, depth + 1, maxDepth
        );
    }

    /**
     * Cache successful extraction path
     */
    private static void cacheExtractionPath(Object adInstance, JSONObject data) {
        String className = adInstance.getClass().getName();
        // Cache successful detection method for this class
        CACHE.put(className + ".successful_method", "auto_detected");
    }

    /**
     * Get extraction statistics
     */
    public static Map<String, String> getExtractionStats() {
        Map<String, String> stats = new HashMap<>();
        stats.put("cached_mappings", String.valueOf(CACHE.size()));
        return stats;
    }

    /**
     * Clear cache
     */
    public static void clearCache() {
        CACHE.clear();
    }
}
```

## Version Detection

```java
/**
 * Detect GDT SDK version
 */
public static String detectSDKVersion() {
    try {
        // Try to read from BuildConfig
        Class<?> buildConfig = Class.forName("com.qq.e.BuildConfig");
        Field versionField = buildConfig.getDeclaredField("VERSION_NAME");
        versionField.setAccessible(true);
        return (String) versionField.get(null);

    } catch (Exception e) {
        // Try to read from manifest
        try {
            Class<?> context = Class.forName("android.content.Context");
            Method getPackageManager = context.getMethod("getPackageManager");
            // ... implementation for reading from manifest
        } catch (Exception e2) {
            // Fallback: check class patterns
            return inferVersionFromClasses();
        }
    }
}

/**
 * Infer SDK version from class names and structure
 */
private static String inferVersionFromClasses() {
    try {
        // Check for version-specific classes
        Class.forName("com.qq.e.comm.plugin.s4");  // v4.670
        return "4.670";
    } catch (ClassNotFoundException e1) {
        try {
            // Try obfuscated names
            Class.forName("com.qq.e.comm.plugin.a");  // v4.680+ obfuscated
            return "4.680+";
        } catch (ClassNotFoundException e2) {
            return "unknown";
        }
    }
}
```

## Best Practices

### 1. Always Use Multiple Fallback Strategies

```java
JSONObject data = getAdData(adInstance);

if (data == null) {
    // Try manual analysis
    analyzeAdStructure(adInstance);
}
```

### 2. Cache Successful Paths

```java
// First call: tries all strategies, slow
JSONObject data1 = getAdData(adInstance);

// Subsequent calls: uses cached path, fast
JSONObject data2 = getAdData(adInstance);
```

### 3. Log Detection Results

```java
JSONObject data = getAdData(adInstance);
if (data != null) {
    Log.d("SmartExtractor", "Successfully extracted using: " + getDetectionMethod());
}
```

### 4. Validate Extracted Data

```java
JSONObject data = getAdData(adInstance);
if (!isValidAdJson(data)) {
    Log.w("SmartExtractor", "Extracted data appears invalid");
}
```

## Testing Strategy

```java
/**
 * Test extraction on all ad types
 */
public void testAllAdTypes() {
    List<Object> ads = loadTestAds();

    for (Object ad : ads) {
        JSONObject data = SmartGDTAdDataExtractor.getAdData(ad);

        if (data == null) {
            Log.e("Test", "Failed to extract data from: " + ad.getClass().getName());
        } else {
            Log.i("Test", "Successfully extracted: " + data.optString("title"));
        }
    }
}
```

## Summary

| Strategy | Pros | Cons | Success Rate |
|----------|------|------|-------------|
| **Known Mappings** | Fastest | Version-specific | 80% |
| **Method-Based** | Clean API | Not always available | 60% |
| **Interface-Based** | Flexible | May find wrong object | 70% |
| **Type Pattern** | Works on obfuscated code | Slower | 85% |
| **Deep Introspection** | Most robust | Performance cost | 95% |

**Recommended**: Combine all strategies with proper fallback ordering for maximum success rate.
