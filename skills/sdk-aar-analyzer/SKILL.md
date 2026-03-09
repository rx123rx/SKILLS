---
name: sdk-aar-analyzer
description: Analyze SDK AAR files to extract data structures and generate reflection-based data extractors. Use this skill when working with SDK reverse engineering, decompiling AAR files, or needing to access internal data structures through reflection.
---

# SDK AAR Analyzer

## Overview

This skill enables systematic analysis of Android SDK AAR files to reverse-engineer internal data structures, identify reflection paths for accessing internal data, and generate utility classes for extracting information. It works with various SDK types including ad SDKs, analytics SDKs, and other third-party libraries.

## Quick Start

To analyze a GDT SDK AAR file:

1. Extract the AAR file contents
2. Decompile the `gdtadv2.jar` plugin to reveal internal class structures
3. Identify ad implementation classes and data storage paths
4. Trace the inheritance chain to locate `s4.M` (JSONObject) field
5. Generate reflection-based data extractor code

## Core Capabilities

### 1. AAR Extraction and Decomilation

**When to use:** When starting with a new SDK AAR file

Extract the AAR contents:
```bash
unzip SDK-X.XXX.XXX.aar -d aar_extracted
```

Decompile the JAR files to access source code:
```bash
cd aar_extracted
# Find JAR files in libs/, assets/, or jni/ directories
jar -xf libs/library.jar
# Or use JADX/Fernflower for better decompilation
```

Key directories to examine:
- `assets/` - May contain plugin JARs or resources
- `libs/` - Library JAR files
- `jars/` - Additional JAR files
- Look for packages containing internal implementations

### 2. Ad Type Identification

Locate ad implementation classes by searching for:

**Public API classes:**
```bash
find . -name "*.java" | xargs grep "class.*Unified.*AD\|class.*SplashAD\|class.*Native.*AD"
```

**Internal plugin implementations:**
```bash
find ./assets/gdt_plugin/gdtadv2_decompiled/sources -name "*.java" | xargs grep -l "extends.*s4\|implements.*RVADI\|implements.*NSPVI"
```

**Ad type enum (l2):**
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

### 3. Data Structure Analysis Workflow

For each data type or feature, follow this workflow:

#### Step 1: Find Public API Class
Locate the user-facing class (e.g., `AdLoader`, `AnalyticsManager`, `SDKClient`)

#### Step 2: Find Internal Implementation
Search for the internal implementation class:
- Look for classes implementing specific interfaces
- Search for classes extending base implementations
- Identify plugin or adapter classes

#### Step 3: Identify Data Storage Field
Find the field that holds the data object:
```bash
grep -r "private.*data\|private.*mData\|private.*config" ./sources
```

#### Step 4: Verify Base Class Inheritance
Confirm the data class extends a common base class:
```bash
grep "extends.*Base\|extends.*Data" <data-class-file>
```

#### Step 5: Locate Data Field
The base class typically contains a data storage field:
```java
protected JSONObject data;  // Stores original JSON data
// or
protected Map<String, Object> dataMap;
```

### 4. Ad Type-Specific Analysis

#### Reward Video Ad (激励视频)
- **Public Class:** `UnifiedRewardVideoAD`
- **Internal Class:** `com.qq.e.comm.plugin.ze`
- **Data Class:** `com.qq.e.comm.plugin.ty` (extends s4)
- **Data Field:** `ze.m`
- **Reflection Path:** `ze.m` → `ty` → `s4.M`

#### Interstitial Ad (插屏)
- **Public Class:** `UnifiedInterstitialAD`
- **Internal Class:** `com.qq.e.comm.plugin.f60`
- **Data Class:** `com.qq.e.comm.plugin.ud` (extends s4)
- **Data Field:** `f60.x`
- **Reflection Path:** `f60.x` → `ud` → `s4.M`

#### Full-Screen Interstitial (全屏插屏)
- **Internal Class:** `com.qq.e.comm.plugin.oe`
- **Data Class:** `com.qq.e.comm.plugin.mo` (extends s4)
- **Data Field:** `oe.B`
- **Reflection Path:** `oe.B` → `mo` → `s4.M`

#### Splash Ad (开屏)
- **Public Class:** `SplashAD`
- **Internal Class:** `com.qq.e.comm.plugin.c20`
- **Manager Class:** `com.qq.e.comm.plugin.j20`
- **Data Class:** `com.qq.e.comm.plugin.nw` (extends s4)
- **Data Field:** `j20.t` (accessed via `j20.b()` method)
- **Reflection Path:** `c20.a` → `j20.b()` → `nw` → `s4.M`

#### Native Unified Ad (原生广告)
- **Public Class:** `NativeUnifiedAD`
- **Internal Class:** `com.qq.e.comm.plugin.nativeadunified.f`
- **Data Class:** `com.qq.e.comm.plugin.at` (extends s4)
- **Data Field:** via `l1<at>` loader list
- **Reflection Path:** `nativeadunified.e.d` → `at` → `s4.M`

#### Banner Ad (横幅)
- **Public Class:** `UnifiedBannerAD`
- **Internal Class:** `com.qq.e.comm.plugin.banner2.b`
- **Adapter:** `BaseBannerAd` (third-party ad adapter)
- **Data Field:** via adapter implementation
- **Note:** Banner ads primarily use third-party platforms; data access depends on specific adapter

#### Native Express Ad (旧版原生)
- **Public Class:** `NativeExpressAD`
- **Data Field:** via adapter implementation
- **Note:** Similar to banner, depends on third-party platform

### 5. Reflection-Based Data Extraction

Generate a data extractor utility class using the identified reflection paths. Include:

1. **Individual data type methods** - One method per data type
2. **Auto-detection method** - Accept any object and determine type
3. **Common field extraction** - Helper methods for common fields
4. **Exception handling** - Robust error handling for reflection failures
5. **Debug output** - Optional logging for troubleshooting

**Key reflection operations:**
```java
Field field = class.getDeclaredField("fieldName");
field.setAccessible(true);
Object value = field.get(objectInstance);
```

**For base class data field access:**
```java
Class<?> superClass = dataObject.getClass().getSuperclass();
Field dataField = superClass.getDeclaredField("data");
dataField.setAccessible(true);
JSONObject jsonData = (JSONObject) dataField.get(dataObject);
```

**For manager pattern:**
```java
Method getter = managerClass.getDeclaredMethod("getData");
getter.setAccessible(true);
Object dataObject = getter.invoke(managerInstance);
```

### 6. Common JSON Fields

Extract these common fields from `s4.M` JSONObject:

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

## Resources

### scripts/

Use this directory for automation scripts:

**extract-code.sh** - Shell script for AAR extraction and JAR decompilation
```bash
./scripts/extract-code.sh SDK-X.XXX.XXX.aar
```

**analyze-sdk.sh** - 完整自动化分析脚本 (推荐使用)
- 自动查找AAR文件
- 自动提取AAR内容
- 自动查找并反编译内部JAR文件
- 自动分析数据结构和内部类
- 自动生成包含数据路径的Markdown报告

使用方法:
```bash
# 方法1: 指定AAR文件路径
./scripts/analyze-sdk.sh /path/to/SDK-X.XXX.XXX.aar

# 方法2: 在AAR文件所在目录执行(自动查找)
cd /path/to/aar/directory
../../.codebuddy/skills/sdk-aar-analyzer/scripts/analyze-sdk.sh
```

输出:
- `output/aar_extracted/` - AAR提取和反编译结果
- `analysis-result.md` - 完整的数据路径分析报告,包含:
  - SDK基本信息
  - 各数据类型的内部类分析
  - 数据路径总览表
  - 反射提取示例代码
  - 常见字段说明

### references/

Reference documentation for detailed analysis:

**ad-types.md** - Complete mapping of all GDT SDK ad types with their internal classes and reflection paths. Includes field lists for each data class.

**reflection-guide.md** - Best practices for reflection-based data access, including ProGuard considerations and SDK version compatibility.

**version-compatibility.md** - Advanced strategies for handling SDK version changes and ProGuard obfuscation. Includes smart detection algorithms and multi-strategy fallback approaches.

## Assets

### assets/

Ready-to-use utility classes:

**SDKDataExtractor.java** - Basic data extractor with known class name mappings for specific SDK versions. Use when you know the exact SDK version.

**SmartSDKDataExtractor.java** - Advanced version-agnostic data extractor that automatically detects SDK version and handles obfuscated class names. Uses multiple fallback strategies including:
- Known version mappings (fastest)
- Method-based access
- Interface-based detection
- Type pattern matching
- Deep introspection (most robust)
- Automatic path caching

**Recommended:** Use `SmartSDKDataExtractor.java` for production use as it handles version differences automatically.

## Important Considerations

1. **SDK Version Compatibility**: Internal implementations may change between SDK versions. Use the smart extraction strategy in `SmartGDTAdDataExtractor.java` which automatically handles version differences through multiple fallback strategies.

2. **ProGuard Obfuscation**: Class and field names may change in production builds. The smart extractor automatically handles obfuscated names by using type pattern matching and deep introspection.

3. **Version Detection**: The smart extractor automatically infers SDK version from class names and applies appropriate extraction strategies.

4. **Multi-Strategy Fallback**: If one extraction method fails, the system automatically tries alternative strategies until data is successfully extracted.

5. **Caching**: Successful extraction paths are cached for fast subsequent access to the same ad type.

6. **Third-Party Platforms**: Banner and native ads heavily rely on third-party ad networks. Data access may not be possible for all platforms.

7. **Exception Handling**: Reflection operations can fail due to security restrictions or SDK changes. Always implement proper error handling.

8. **Performance Impact**: Reflection has overhead. The smart extractor uses caching to minimize repeated reflection operations.

9. **Legal Compliance**: Ensure reverse engineering complies with SDK license terms and applicable laws.

## Troubleshooting

**Problem:** Cannot find implementation class
- Search for interface implementations using grep
- Look for classes extending base implementations
- Check plugin JAR files

**Problem:** Reflection fails with NoSuchFieldException
- Verify field name spelling and accessibility
- Check if field is obfuscated in production build
- Examine decompiled code for actual field names
- Try alternative extraction strategies

**Problem:** Returns null or wrong data
- Verify the object type matches expected implementation class
- Check if data has been loaded successfully
- Ensure data field has been populated
- Verify inheritance chain is correct

**Problem:** ClassNotFoundException
- Confirm class path is correct for target SDK version
- Check if class is in the decompiled JAR, not public API
- Verify package structure matches SDK layout
