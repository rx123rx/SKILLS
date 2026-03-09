# GDT SDK Reflection Guide

Best practices for using reflection to access GDT SDK internal ad data structures.

## Basic Reflection Operations

### Accessing Fields

```java
// Get a field by name
Field field = classObject.getDeclaredField("fieldName");
field.setAccessible(true);
Object value = field.get(objectInstance);
```

### Accessing Methods

```java
// Get a method by name and parameter types
Method method = classObject.getDeclaredMethod("methodName", parameterTypes...);
method.setAccessible(true);
Object result = method.invoke(objectInstance, args...);
```

### Accessing Parent Class Fields

```java
// Traverse inheritance hierarchy
Class<?> currentClass = objectInstance.getClass();
while (currentClass != null && !currentClass.getName().equals("com.qq.e.comm.plugin.s4")) {
    currentClass = currentClass.getSuperclass();
}

if (currentClass != null) {
    Field mField = currentClass.getDeclaredField("M");
    mField.setAccessible(true);
    JSONObject jsonData = (JSONObject) mField.get(objectInstance);
}
```

---

## Common Patterns

### Pattern 1: Direct Field Access

Used for: Reward Video, Interstitial, Full-Screen Interstitial

```java
public static JSONObject getSimpleAdData(Object adInstance, String fieldName) {
    try {
        Field dataField = adInstance.getClass().getDeclaredField(fieldName);
        dataField.setAccessible(true);
        Object dataObject = dataField.get(adInstance);

        return getS4MField(dataObject);
    } catch (Exception e) {
        e.printStackTrace();
        return null;
    }
}
```

### Pattern 2: Method-Based Access

Used for: Splash Ad

```java
public static JSONObject getSplashAdData(Object adInstance) {
    try {
        // Get manager object via field
        Field aField = adInstance.getClass().getDeclaredField("a");
        aField.setAccessible(true);
        Object managerObject = aField.get(adInstance);

        // Call method to get data object
        Method bMethod = managerObject.getClass().getDeclaredMethod("b");
        bMethod.setAccessible(true);
        Object dataObject = bMethod.invoke(managerObject);

        return getS4MField(dataObject);
    } catch (Exception e) {
        e.printStackTrace();
        return null;
    }
}
```

### Pattern 3: List-Based Access

Used for: Native Unified Ad

```java
public static List<JSONObject> getNativeAdDataList(Object adInstance) {
    try {
        List<JSONObject> result = new ArrayList<>();

        // Get loader list
        Field loaderField = adInstance.getClass().getDeclaredField("e");
        loaderField.setAccessible(true);
        Object loaderList = loaderField.get(adInstance);

        // Iterate and extract data
        if (loaderList instanceof Collection) {
            for (Object item : (Collection<?>) loaderList) {
                JSONObject jsonData = getS4MField(item);
                if (jsonData != null) {
                    result.add(jsonData);
                }
            }
        }

        return result;
    } catch (Exception e) {
        e.printStackTrace();
        return Collections.emptyList();
    }
}
```

### Pattern 4: Adapter-Based Access

Used for: Banner, Native Express Ad

```java
public static JSONObject getAdapterAdData(Object adapterInstance) {
    try {
        // Try to find s4.M through adapter
        // Implementation depends on specific adapter

        // Check if adapter has s4.M directly
        Class<?> adapterClass = adapterInstance.getClass();
        Class<?> superClass = adapterClass.getSuperclass();

        while (superClass != null) {
            try {
                Field mField = superClass.getDeclaredField("M");
                mField.setAccessible(true);
                return (JSONObject) mField.get(adapterInstance);
            } catch (NoSuchFieldException e) {
                superClass = superClass.getSuperclass();
            }
        }

        return null;
    } catch (Exception e) {
        e.printStackTrace();
        return null;
    }
}
```

---

## ProGuard Obfuscation

### Understanding Obfuscated Names

In production builds, class and field names are often obfuscated:

**Original:**
```java
com.qq.e.comm.plugin.ze
    private ty m;
```

**Obfuscated:**
```java
com.qq.e.comm.plugin.a
    private c b;
```

### Strategies for Handling Obfuscation

#### 1. Use Type-Based Search

Instead of searching by name, search by type:

```java
// Find field by type
Field[] fields = classObject.getDeclaredFields();
for (Field field : fields) {
    if (field.getType().getName().contains("ty")) {
        // Found the data field
        field.setAccessible(true);
        Object dataObject = field.get(objectInstance);
        break;
    }
}
```

#### 2. Use Reflection with Type Check

```java
public static JSONObject getAdDataByType(Object adInstance, String expectedTypeName) {
    try {
        Field[] fields = adInstance.getClass().getDeclaredFields();

        for (Field field : fields) {
            field.setAccessible(true);
            Object value = field.get(adInstance);

            if (value != null && value.getClass().getName().contains(expectedTypeName)) {
                return getS4MField(value);
            }
        }

        return null;
    } catch (Exception e) {
        e.printStackTrace();
        return null;
    }
}
```

#### 3. Maintain Mapping Table

Create a mapping table for different SDK versions:

```java
public static class FieldMapping {
    String sdkVersion;
    Map<String, String> fieldMappings;
}

// Example mapping
FieldMapping v4_670 = new FieldMapping();
v4_670.sdkVersion = "4.670.1540";
v4_670.fieldMappings = Map.of(
    "ze", "ze",  // Non-obfuscated
    "f60", "f60",
    "ze.m", "ze.m"
);

FieldMapping v4_680_obfuscated = new FieldMapping();
v4_680_obfuscated.sdkVersion = "4.680.*";
v4_680_obfuscated.fieldMappings = Map.of(
    "ze", "a",  // Obfuscated to 'a'
    "f60", "b",
    "ze.m", "a.b"
);
```

---

## SDK Version Compatibility

### Version Detection

```java
public static String getSDKVersion() {
    try {
        Class<?> versionClass = Class.forName("com.qq.e.comm.util.DeviceInfo");
        Field versionField = versionClass.getDeclaredField("SDK_VERSION");
        versionField.setAccessible(true);
        return (String) versionField.get(null);
    } catch (Exception e) {
        return "unknown";
    }
}
```

### Version-Specific Handling

```java
public static JSONObject getAdDataByVersion(Object adInstance, String adType) {
    String version = getSDKVersion();

    if (version.startsWith("4.670")) {
        // Use version 4.670 field names
        return getAdDataLegacy(adInstance, adType);
    } else if (version.startsWith("4.680")) {
        // Use version 4.680 field names (may be obfuscated)
        return getAdDataModern(adInstance, adType);
    } else {
        // Fallback to type-based search
        return getAdDataByType(adInstance, "s4");
    }
}
```

---

## Exception Handling

### Best Practices

```java
public static JSONObject getAdDataSafely(Object adInstance) {
    try {
        // Check if object is null
        if (adInstance == null) {
            Log.e("GDTExtractor", "Ad instance is null");
            return null;
        }

        // Check class type
        String className = adInstance.getClass().getName();
        Log.d("GDTExtractor", "Extracting data from: " + className);

        // Get the data
        JSONObject jsonData = extractDataInternal(adInstance);

        // Check if JSON is null or empty
        if (jsonData == null || jsonData.length() == 0) {
            Log.w("GDTExtractor", "Extracted JSON is null or empty");
            return null;
        }

        return jsonData;

    } catch (ClassNotFoundException e) {
        Log.e("GDTExtractor", "Class not found: " + e.getMessage());
        return null;
    } catch (NoSuchFieldException e) {
        Log.e("GDTExtractor", "Field not found: " + e.getMessage());
        return null;
    } catch (NoSuchMethodException e) {
        Log.e("GDTExtractor", "Method not found: " + e.getMessage());
        return null;
    } catch (IllegalAccessException e) {
        Log.e("GDTExtractor", "Illegal access: " + e.getMessage());
        return null;
    } catch (InvocationTargetException e) {
        Log.e("GDTExtractor", "Method invocation failed: " + e.getMessage());
        return null;
    } catch (Exception e) {
        Log.e("GDTExtractor", "Unexpected error: " + e.getMessage());
        return null;
    }
}
```

### Graceful Degradation

```java
public static JSONObject getAdDataWithFallback(Object adInstance) {
    // Try primary method
    JSONObject jsonData = getAdDataPrimary(adInstance);
    if (jsonData != null) {
        return jsonData;
    }

    // Try fallback method 1: type-based search
    jsonData = getAdDataByType(adInstance, "ty");
    if (jsonData != null) {
        return jsonData;
    }

    // Try fallback method 2: introspection
    jsonData = getAdDataByIntrospection(adInstance);
    if (jsonData != null) {
        return jsonData;
    }

    // All methods failed
    Log.w("GDTExtractor", "All extraction methods failed");
    return null;
}
```

---

## Performance Optimization

### Cache Field References

```java
public static class ReflectionCache {
    private static final Map<String, Field> fieldCache = new ConcurrentHashMap<>();

    public static Field getCachedField(Class<?> clazz, String fieldName) throws NoSuchFieldException {
        String cacheKey = clazz.getName() + "." + fieldName;

        return fieldCache.computeIfAbsent(cacheKey, key -> {
            try {
                Field field = clazz.getDeclaredField(fieldName);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
```

### Batch Processing

```java
public static List<JSONObject> batchExtractAdData(List<Object> adInstances) {
    return adInstances.parallelStream()
        .map(GDTAdDataExtractor::getAdData)
        .filter(Objects::nonNull)
        .collect(Collectors.toList());
}
```

---

## Security Considerations

### Check Reflection Permissions

```java
public static boolean checkReflectionPermission() {
    try {
        // Try a simple reflection operation
        Class<?> testClass = String.class;
        Field field = testClass.getDeclaredField("hash");
        field.setAccessible(true);
        return true;
    } catch (SecurityException e) {
        Log.e("GDTExtractor", "Reflection permission denied");
        return false;
    } catch (Exception e) {
        // Other exceptions are OK, just testing permission
        return true;
    }
}
```

### Handle Security Manager

If the app uses a SecurityManager:

```java
public static JSONObject getAdDataWithSecurityCheck(Object adInstance) {
    SecurityManager sm = System.getSecurityManager();
    if (sm != null) {
        try {
            sm.checkPermission(new ReflectPermission("suppressAccessChecks"));
        } catch (SecurityException e) {
            Log.e("GDTExtractor", "Security manager blocks reflection");
            return null;
        }
    }

    // Safe to proceed with reflection
    return getAdDataSafely(adInstance);
}
```

---

## Debugging

### Enable Detailed Logging

```java
public static JSONObject getAdDataDebug(Object adInstance) {
    Log.d("GDTExtractor", "=== Starting ad data extraction ===");
    Log.d("GDTExtractor", "Object class: " + adInstance.getClass().getName());

    try {
        // Log all fields
        Field[] fields = adInstance.getClass().getDeclaredFields();
        for (Field field : fields) {
            Log.d("GDTExtractor", "Found field: " + field.getName() + " (" + field.getType().getName() + ")");
        }

        // Extract data
        JSONObject jsonData = extractDataInternal(adInstance);

        // Log result
        if (jsonData != null) {
            Log.d("GDTExtractor", "Extracted JSON: " + jsonData.toString());
        } else {
            Log.w("GDTExtractor", "Failed to extract JSON");
        }

        return jsonData;

    } catch (Exception e) {
        Log.e("GDTExtractor", "Extraction failed", e);
        return null;
    }
}
```

### Test Field Access

```java
public static void testFieldAccess(Object instance) {
    Field[] fields = instance.getClass().getDeclaredFields();

    for (Field field : fields) {
        try {
            field.setAccessible(true);
            Object value = field.get(instance);
            Log.d("GDTExtractor", field.getName() + " = " + value);
        } catch (Exception e) {
            Log.w("GDTExtractor", "Cannot access " + field.getName() + ": " + e.getMessage());
        }
    }
}
```

---

## Common Pitfalls

### 1. Wrong Object Type

**Problem:** Passing wrong type of object
```java
// Wrong
JSONObject data = getRewardVideoData(splashAD);  // Wrong!
```

**Solution:** Validate object type
```java
public static JSONObject getRewardVideoData(Object adInstance) {
    if (!adInstance.getClass().getName().contains("ze")) {
        Log.e("GDTExtractor", "Invalid object type for reward video");
        return null;
    }
    // ...
}
```

### 2. Field Not Yet Initialized

**Problem:** Accessing field before ad loads
```java
// Ad not loaded yet
JSONObject data = getAdData(unloadedAd);  // Returns null
```

**Solution:** Check ad is loaded
```java
public static JSONObject getAdDataOnlyIfLoaded(Object adInstance) {
    // Check if ad is loaded first
    if (!isAdLoaded(adInstance)) {
        Log.w("GDTExtractor", "Ad not loaded yet");
        return null;
    }
    return getAdData(adInstance);
}
```

### 3. Thread Safety

**Problem:** Accessing from wrong thread
```java
// Called from background thread
new Thread(() -> {
    JSONObject data = getAdData(adInstance);  // May fail
}).start();
```

**Solution:** Ensure thread safety
```java
public static synchronized JSONObject getAdDataThreadSafe(Object adInstance) {
    return getAdData(adInstance);
}
```

---

## Testing

### Unit Test Template

```java
@Test
public void testRewardVideoDataExtraction() {
    // Create test ad instance
    Object rewardVideoAd = createTestRewardVideoAd();

    // Extract data
    JSONObject jsonData = GDTAdDataExtractor.getRewardVideoData(rewardVideoAd);

    // Assert
    assertNotNull(jsonData);
    assertFalse(jsonData.length() == 0);
    assertTrue(jsonData.has("title"));
}
```

### Integration Test Template

```java
@Test
public void testRealAdExtraction() {
    // Load real ad
    UnifiedRewardVideoAD ad = new UnifiedRewardVideoAD(activity, "posId", listener);
    ad.loadAd();

    // Wait for load
    waitForAdLoad(ad);

    // Extract data
    JSONObject data = GDTAdDataExtractor.getRewardVideoData(ad);

    // Validate
    assertNotNull(data);
    assertTrue(data.has("title"));
    assertTrue(data.has("img"));
}
```

---

## References

- [Java Reflection API Documentation](https://docs.oracle.com/javase/8/docs/api/java/lang/reflect/package-summary.html)
- [Android Security and Permissions](https://developer.android.com/guide/topics/permissions/overview)
- [ProGuard Obfuscation](https://www.guardsquare.com/manual/home)
