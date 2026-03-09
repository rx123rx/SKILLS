# GDT SDK Ad Types Reference

Complete mapping of all GDT SDK ad types with their internal classes, data structures, and reflection paths.

## Ad Type Enum (l2)

```java
public enum l2 {
    SPLASH(4),
    NATIVEEXPRESSAD(9),
    REWARDVIDEOAD(11),
    NATIVEUNIFIEDAD(12),
    UNIFIED_BANNER(13),
    UNIFIED_INTERSTITIAL(14),
    UNIFIED_INTERSTITIAL_FULLSCREEN(22)
}
```

## 1. Reward Video Ad (激励视频广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `REWARDVIDEOAD` (11) |
| **Public Class** | `UnifiedRewardVideoAD` |
| **Internal Class** | `com.qq.e.comm.plugin.ze` |
| **Data Class** | `com.qq.e.comm.plugin.ty` (extends s4) |
| **Data Field** | `ze.m` |
| **Reflection Path** | `ze.m` → `ty` → `s4.M` |
| **Interface** | `RVADI` |

### Data Class: ty
```java
public class ty extends s4 {
    String L1;              // String field
    private vy M1;          // Video-related object
    String N1;              // String field
    int O1;                 // Integer field
    private boolean P1;     // Boolean field
}
```

### Reflection Code
```java
Field mField = ze.class.getDeclaredField("m");
mField.setAccessible(true);
ty tyObject = (ty) mField.get(rewardVideoAD);

Field MField = ty.class.getSuperclass().getDeclaredField("M");
MField.setAccessible(true);
JSONObject jsonData = (JSONObject) MField.get(tyObject);
```

---

## 2. Interstitial Ad (插屏广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `UNIFIED_INTERSTITIAL` (14) |
| **Public Class** | `UnifiedInterstitialAD` |
| **Internal Class** | `com.qq.e.comm.plugin.f60` |
| **Data Class** | `com.qq.e.comm.plugin.ud` (extends s4) |
| **Data Field** | `f60.x` |
| **Reflection Path** | `f60.x` → `ud` → `s4.M` |

### Data Class: ud
```java
public class ud extends s4 {
    private int L1;          // Minimum video duration
    private int M1;          // Maximum video duration
    private VideoOption N1;  // Video option
    String O1;               // End card URL
    List<String> P1;        // Image list
    int Q1;                  // Pattern type
}
```

### Reflection Code
```java
Field xField = f60.class.getDeclaredField("x");
xField.setAccessible(true);
ud udObject = (ud) xField.get(interstitialAD);

Field MField = ud.class.getSuperclass().getDeclaredField("M");
MField.setAccessible(true);
JSONObject jsonData = (JSONObject) MField.get(udObject);
```

---

## 3. Full-Screen Interstitial (全屏插屏广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `UNIFIED_INTERSTITIAL_FULLSCREEN` (22) |
| **Internal Class** | `com.qq.e.comm.plugin.oe` |
| **Data Class** | `com.qq.e.comm.plugin.mo` (extends s4) |
| **Data Field** | `oe.B` |
| **Reflection Path** | `oe.B` → `mo` → `s4.M` |

### Data Class: mo
```java
public class mo extends s4 {
    String L1;              // End card URL
    int M1;                 // Card display time
}
```

### Reflection Code
```java
Field BField = oe.class.getDeclaredField("B");
BField.setAccessible(true);
mo moObject = (mo) BField.get(fullScreenInterstitialAD);

Field MField = mo.class.getSuperclass().getDeclaredField("M");
MField.setAccessible(true);
JSONObject jsonData = (JSONObject) MField.get(moObject);
```

---

## 4. Splash Ad (开屏广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `SPLASH` (4) |
| **Public Class** | `SplashAD` |
| **Internal Class** | `com.qq.e.comm.plugin.c20` |
| **Manager Class** | `com.qq.e.comm.plugin.j20` |
| **Data Class** | `com.qq.e.comm.plugin.nw` (extends s4) |
| **Data Field** | `j20.t` (accessed via `j20.b()` method) |
| **Reflection Path** | `c20.a` → `j20.b()` → `nw` → `s4.M` |
| **Interface** | `NSPVI` |

### Implementation Class: c20
```java
public class c20 implements NSPVI, xl<nw>, rm, on, il, rk, q20.b {
    private nw i;          // Splash ad data object
    private final j20 a;   // Splash ad manager
}
```

### Manager Class: j20
```java
public class j20 {
    private nw t;          // Splash ad data object

    public nw b() {
        return this.t;
    }

    void a(nw nwVar) {
        this.t = nwVar;
        this.u = q5.a(nwVar);
    }
}
```

### Data Class: nw
```java
public class nw extends s4 {
    int L1;                   // Integer field
    boolean M1;              // Boolean field
    boolean N1;              // Boolean field
    String O1;               // String field
    int P1;                  // Integer field
    int Q1;                  // Integer field
    private List<w10> R1;     // List field
    String S1;               // String field
    String T1;               // String field
    String U1;               // String field
    private nw V1;           // nw type field
    private Boolean W1;       // Boolean field
    private boolean X1;       // Boolean field
}
```

### Reflection Code
```java
// Get c20.a field
Field aField = c20.class.getDeclaredField("a");
aField.setAccessible(true);
j20 j20Object = (j20) aField.get(c20Instance);

// Call j20.b() method to get nw object
Method bMethod = j20.class.getDeclaredMethod("b");
bMethod.setAccessible(true);
nw nwObject = (nw) bMethod.invoke(j20Object);

// Get s4.M field
Field MField = nw.class.getSuperclass().getDeclaredField("M");
MField.setAccessible(true);
JSONObject jsonData = (JSONObject) MField.get(nwObject);
```

---

## 5. Native Unified Ad (原生广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `NATIVEUNIFIEDAD` (12) |
| **Public Class** | `NativeUnifiedAD` |
| **Internal Class** | `com.qq.e.comm.plugin.nativeadunified.f` |
| **Data Class** | `com.qq.e.comm.plugin.at` (extends s4) |
| **Data Field** | via `l1<at>` loader list |
| **Reflection Path** | `nativeadunified.e.d` → `at` → `s4.M` |

### Internal Class: nativeadunified.f
```java
public class f extends LiteAbstractAD<NATIVEUnifiedADDataListener> {
    private final l1<at> e;  // Loader list
}
```

### Adapter Class: nativeadunified.e
```java
public class e implements NATIVEUnifiedADDataListener, rv {
    private final at d;      // Native ad data object
}
```

### Data Class: at
```java
public class at extends s4 {
    int L1;                  // Integer field
    List<String> M1;         // String list
    String N1;               // String field
    private int O1;          // Private integer field
    private double P1;        // Private double field
    private String Q1;        // Private string field
    private int R1;          // Private integer field
    private long S1;         // Private long field
    private int T1;          // Private integer field
}
```

### Reflection Code
```java
// Native ads may return multiple ad objects
// Access via adapter or iterate through loader list

Field dField = adapterClass.getDeclaredField("d");
dField.setAccessible(true);
at atObject = (at) dField.get(adapterInstance);

Field MField = at.class.getSuperclass().getDeclaredField("M");
MField.setAccessible(true);
JSONObject jsonData = (JSONObject) MField.get(atObject);
```

---

## 6. Banner Ad (横幅广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `UNIFIED_BANNER` (13) |
| **Public Class** | `UnifiedBannerAD` |
| **Internal Class** | `com.qq.e.comm.plugin.banner2.b` |
| **Adapter** | `BaseBannerAd` (third-party ad adapter) |
| **Data Field** | via adapter implementation |
| **Interface** | `IIAD`, `UBVI` |

### Implementation Class: banner2.b
```java
public class b extends LiteAbstractAD<UBVI> implements UBVI {
    private BaseBannerAd e;  // Third-party banner adapter
}
```

### Note:
Banner ads primarily use third-party ad networks. Data access depends on the specific third-party platform implementation. If the third-party ad is also from GDT, you may be able to access `s4.M`.

---

## 7. Native Express Ad (旧版原生广告)

| Property | Value |
|----------|-------|
| **Enum Value** | `NATIVEEXPRESSAD` (9) |
| **Public Class** | `NativeExpressAD` |
| **Data Field** | via adapter implementation |

### Note:
Similar to banner ads, native express ads use third-party ad platforms. Data access is platform-dependent.

---

## Base Class: s4

All ad data classes extend from the `s4` base class, which contains the original JSON data.

```java
public class s4 {
    protected JSONObject M;  // Original ad JSON data

    public s4(String str, String str2, String str3, l2 l2Var, JSONObject jSONObject, cc ccVar) {
        // ...
        this.M = jSONObject;  // Store original JSON
        // ...
    }

    // Common fields inherited by all ad types
    private String f0;
    private String g0;
    private String h0;
    private l2 i0;
    private cc j0;
}
```

---

## Common JSON Fields

The `s4.M` JSONObject typically contains these fields:

| Field | Type | Description |
|-------|------|-------------|
| `title` | String | Ad title |
| `desc` | String | Ad description |
| `img` | String | Primary image URL |
| `img2` | String | Secondary image URL |
| `img_list` | JSONArray | List of image URLs |
| `video_url` | String | Video file URL |
| `endcard` | String | End card image URL |
| `ctatext` | String | CTA button text |
| `pattern_type` | int | Ad pattern type |
| `card_show_time` | int | Card display duration (ms) |
| `slot` | JSONArray | Slot information |
| `open_mini_program` | JSONObject | Mini program configuration |
| `apurl` | String | Some URL |
| `rl` | String | Some URL |
| `rot_index` | int | Rotation index |
| `click_mo_url` | JSONArray | Click monitoring URLs |

---

## Summary Table

| Ad Type | Public Class | Internal Class | Data Class | Data Field | Difficulty |
|---------|--------------|----------------|------------|------------|------------|
| **Reward Video** | `UnifiedRewardVideoAD` | `ze` | `ty` | `ze.m` | ⭐ Simple |
| **Interstitial** | `UnifiedInterstitialAD` | `f60` | `ud` | `f60.x` | ⭐ Simple |
| **Full-Screen** | - | `oe` | `mo` | `oe.B` | ⭐ Simple |
| **Splash** | `SplashAD` | `c20` | `nw` | `j20.t` (via `j20.b()`) | ⭐⭐ Medium |
| **Native Unified** | `NativeUnifiedAD` | `nativeadunified.f` | `at` | via `l1<at>` | ⭐⭐⭐ Complex |
| **Banner** | `UnifiedBannerAD` | `banner2.b` | - | via `BaseBannerAd` | ⭐⭐⭐⭐ Complex |
| **Native Express** | `NativeExpressAD` | Adapter | - | via adapter | ⭐⭐⭐⭐ Complex |

---

## Search Patterns

Use these grep patterns to find relevant classes:

```bash
# Find all classes extending s4
find . -name "*.java" | xargs grep "extends s4"

# Find implementation classes
find ./assets/gdt_plugin/gdtadv2_decompiled/sources -name "*.java" | xargs grep -l "implements.*RVADI\|implements.*NSPVI\|implements.*IIAD"

# Find data fields
grep -r "private.*s4\|private.*ty\|private.*ud\|private.*nw" ./assets/gdt_plugin/gdtadv2_decompiled/sources

# Find ze, f60, oe, c20 implementations
find . -name "*.java" | xargs grep -E "^public class (ze|f60|oe|c20|j20|nw|ud|mo|ty|at|gz|qz)"
```
