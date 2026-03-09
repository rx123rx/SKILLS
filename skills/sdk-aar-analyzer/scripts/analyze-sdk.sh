#!/bin/bash

###############################################################################
# GDT SDK 自动化分析脚本
# 功能: 自动提取AAR、反编译JAR、分析广告数据路径
# 使用方法: ./analyze-sdk.sh [AAR文件路径]
###############################################################################

set -e  # 遇到错误立即退出

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

log_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 检查参数
if [ $# -eq 0 ]; then
    log_warn "使用方法: $0 <AAR文件路径>"
    log_warn "未提供参数,将在当前目录查找AAR文件..."
    AAR_FILE=$(find . -maxdepth 1 -name "*.aar" -type f | head -1)
    if [ -z "$AAR_FILE" ]; then
        log_error "当前目录未找到AAR文件"
        exit 1
    fi
    log_info "找到AAR文件: $AAR_FILE"
else
    AAR_FILE="$1"
fi

# 检查文件是否存在
if [ ! -f "$AAR_FILE" ]; then
    log_error "文件不存在: $AAR_FILE"
    exit 1
fi

# 设置输出目录
OUTPUT_DIR="output/aar_extracted"
DECOMPILED_DIR="$OUTPUT_DIR/decompiled"
SOURCES_DIR="$DECOMPILED_DIR/sources"
RESOURCES_DIR="$DECOMPILED_DIR/resources"

# 步骤1: 提取AAR文件
log_info "步骤1/5: 提取AAR文件..."
rm -rf "$OUTPUT_DIR"
mkdir -p "$OUTPUT_DIR"
unzip -q "$AAR_FILE" -d "$OUTPUT_DIR"
log_info "AAR文件提取完成"

# 步骤2: 查找gdtadv2.jar
log_info "步骤2/5: 查找gdtadv2.jar..."
GDT_PLUGIN_DIR=$(find "$OUTPUT_DIR" -type d -name "gdt_plugin" 2>/dev/null | head -1)
if [ -z "$GDT_PLUGIN_DIR" ]; then
    log_error "未找到gdt_plugin目录"
    exit 1
fi

JAR_FILE=$(find "$GDT_PLUGIN_DIR" -name "gdtadv2.jar" -type f 2>/dev/null | head -1)
if [ -z "$JAR_FILE" ]; then
    log_error "未找到gdtadv2.jar"
    exit 1
fi
log_info "找到gdtadv2.jar: $JAR_FILE"

# 步骤3: 反编译JAR文件
log_info "步骤3/5: 反编译JAR文件..."
mkdir -p "$SOURCES_DIR"
mkdir -p "$RESOURCES_DIR"

# 获取绝对路径
JAR_FILE_ABS=$(cd "$(dirname "$JAR_FILE")" && pwd)/$(basename "$JAR_FILE")

# 使用jad进行反编译
if command -v jad &> /dev/null; then
    log_info "使用jad反编译..."
    cd "$SOURCES_DIR"
    jar -xf "$JAR_FILE_ABS"
    # 移动assets和lib到resources目录
    if [ -d "assets" ]; then
        mv assets/* "$RESOURCES_DIR/" 2>/dev/null || true
        rmdir assets 2>/dev/null || true
    fi
    if [ -d "lib" ]; then
        mv lib/* "$RESOURCES_DIR/" 2>/dev/null || true
        rmdir lib 2>/dev/null || true
    fi
    # 反编译class文件
    find . -name "*.class" | while read classfile; do
        mkdir -p "$(dirname "${classfile%.class}.java")"
        jad -d "$(dirname "${classfile%.class}.java")" -sjava -o "$classfile" 2>/dev/null || true
    done
    cd - > /dev/null
elif command -v jadx &> /dev/null; then
    log_info "使用jadx反编译DEX文件..."
    # 直接使用jadx反编译JAR文件(会自动处理DEX)
    jadx -d "$SOURCES_DIR" "$JAR_FILE_ABS" 2>/dev/null || {
        log_warn "jadx反编译失败,尝试提取DEX内容..."
        # 提取JAR内容
        cd "$SOURCES_DIR"
        jar -xf "$JAR_FILE_ABS"
        # 移动assets和lib到resources目录
        if [ -d "assets" ]; then
            mv assets/* "$RESOURCES_DIR/" 2>/dev/null || true
            rmdir assets 2>/dev/null || true
        fi
        if [ -d "lib" ]; then
            mv lib/* "$RESOURCES_DIR/" 2>/dev/null || true
            rmdir lib 2>/dev/null || true
        fi
        cd - > /dev/null
    }
    # 清理jadx生成的冗余目录层级
    if [ -d "$SOURCES_DIR/sources" ]; then
        log_info "清理冗余目录结构..."
        # 将sources/sources/*移动到sources/
        mv "$SOURCES_DIR/sources"/* "$SOURCES_DIR/" 2>/dev/null || true
        # 删除空的sources/sources目录
        rmdir "$SOURCES_DIR/sources" 2>/dev/null || true
    fi
    # 移动assets和lib到resources
    if [ -d "$SOURCES_DIR/assets" ]; then
        mv "$SOURCES_DIR/assets"/* "$RESOURCES_DIR/" 2>/dev/null || true
        rmdir "$SOURCES_DIR/assets" 2>/dev/null || true
    fi
    if [ -d "$SOURCES_DIR/lib" ]; then
        mv "$SOURCES_DIR/lib"/* "$RESOURCES_DIR/" 2>/dev/null || true
        rmdir "$SOURCES_DIR/lib" 2>/dev/null || true
    fi
else
    log_warn "未找到jad或jadx反编译工具,仅提取class文件..."
    cd "$SOURCES_DIR"
    jar -xf "$JAR_FILE_ABS"
    # 移动assets和lib到resources目录
    if [ -d "assets" ]; then
        mv assets/* "$RESOURCES_DIR/" 2>/dev/null || true
        rmdir assets 2>/dev/null || true
    fi
    if [ -d "lib" ]; then
        mv lib/* "$RESOURCES_DIR/" 2>/dev/null || true
        rmdir lib 2>/dev/null || true
    fi
    cd - > /dev/null
fi

# 同时提取DEX内容用于字符串分析
cd "$GDT_PLUGIN_DIR"
if [ -f "classes.dex" ]; then
    log_info "提取DEX内容用于字符串分析..."
    cp classes.dex "$DECOMPILED_DIR/"
fi
cd - > /dev/null

log_info "JAR文件反编译完成"

# 步骤3.5: 自动检测数据基类和广告数据类
log_info "步骤3.5: 检测数据类..."

# 定义广告类型数组(广告名称,适配器类名)
declare -a AD_TYPES=(
    "激励视频:rewardvideo.ANRewardVideoAdAdapter"
    "原生:nativeadunified.ANNativeUnifiedAdAdapter"
)

# 查找所有plugin包下的类
ALL_PLUGIN_CLASSES=$(find "$SOURCES_DIR/com/qq/e/comm/plugin" -name "*.java" -type f 2>/dev/null | xargs -n1 basename | sed 's/\.java$//' | sort -u)

log_info "找到 $(echo "$ALL_PLUGIN_CLASSES" | wc -w) 个plugin类"

# 检测数据基类(包含JSONObject M字段的类)
BASE_CLASS=""
for class_name in $ALL_PLUGIN_CLASSES; do
    if [ -f "$SOURCES_DIR/com/qq/e/comm/plugin/$class_name.java" ]; then
        # 检查是否包含protected JSONObject M字段
        if grep -q "protected JSONObject M" "$SOURCES_DIR/com/qq/e/comm/plugin/$class_name.java" 2>/dev/null; then
            BASE_CLASS="$class_name"
            log_info "检测到数据基类: $class_name"
            break
        fi
    fi
done

if [ -z "$BASE_CLASS" ]; then
    BASE_CLASS="Unknown"
    log_warn "未检测到数据基类"
fi

# 分析每种广告类型的数据类
# macOS不支持关联数组,使用临时文件代替
TEMP_AD_DATA_FILE=$(mktemp)
TEMP_AD_DETAILS_FILE=$(mktemp)

for ad_info in "${AD_TYPES[@]}"; do
    ad_name="${ad_info%%:*}"
    impl_class="${ad_info##*:}"

    # 查找适配器类(将.替换为/)
    adapter_path=$(echo "$impl_class" | tr '.' '/')
    adapter_file="$SOURCES_DIR/com/qq/e/comm/plugin/$adapter_path.java"

    if [ -f "$adapter_file" ]; then
        log_info "处理 $ad_name: $impl_class"

        # 查找delegate字段
        delegate_field=$(grep -oE "private [a-zA-Z0-9_<>]+ [a-z]+[A-Z][a-zA-Z]+Delegate;" "$adapter_file" 2>/dev/null | grep -oE "[a-z]+[A-Z][a-zA-Z]+Delegate" | head -1)
        if [ -z "$delegate_field" ]; then
            delegate_field=$(grep -oE "private [a-zA-Z0-9_<>]+ [a-z]+Delegate;" "$adapter_file" 2>/dev/null | grep -oE "[a-z]+Delegate" | head -1)
        fi

        if [ -z "$delegate_field" ]; then
            # 尝试匹配 "private [type] delegate;" 模式
            delegate_field=$(grep -oE "private [a-zA-Z0-9_<>]+ delegate;" "$adapter_file" 2>/dev/null | grep -oE "delegate" | head -1)
        fi

        if [ -z "$delegate_field" ]; then
            # 尝试匹配包含Delegate的字段名
            delegate_field=$(grep -oE "private [a-zA-Z0-9_<>]+ [a-z][a-zA-Z0-9_]*[Dd]elegate;" "$adapter_file" 2>/dev/null | grep -oE "[a-z][a-zA-Z0-9_]*[Dd]elegate" | head -1)
        fi

        if [ -z "$delegate_field" ]; then
            # 尝试更宽松的模式
            delegate_field=$(grep -oE "private [a-zA-Z0-9_]+ [a-z][0-9];" "$adapter_file" 2>/dev/null | grep -oE "[a-z][0-9]" | head -1)
        fi

        if [ -n "$delegate_field" ]; then
            # 获取delegate类名(可能包含包路径)
            delegate_full_type=$(grep -oE "private [a-zA-Z0-9_<>]+ $delegate_field;" "$adapter_file" 2>/dev/null | grep -oE "private [a-zA-Z0-9_<>]+" | sed 's/private //' | head -1)

            # 检查是否包含包路径
            if echo "$delegate_full_type" | grep -q '\.'; then
                # 包含包路径,如 nativeadunified.f
                delegate_file=$(find "$SOURCES_DIR/com/qq/e/comm/plugin" -name "${delegate_full_type}.java" -type f 2>/dev/null | head -1)
            else
                # 没有包路径,在plugin根包中查找
                delegate_file="$SOURCES_DIR/com/qq/e/comm/plugin/${delegate_full_type}.java"
            fi

        if [ -n "$delegate_file" ]; then
            # 在delegate类中查找数据字段(优先查找 h1<数据类> 类型)
            h1_line=$(grep -E "private h1<[a-z]+> [a-z]" "$delegate_file" 2>/dev/null | head -1)
            if [ -n "$h1_line" ]; then
                # 提取字段名 (匹配 h1<xxx> 后面的字母)
                data_field=$(echo "$h1_line" | grep -oE "> [a-z]" | sed 's/> //' | head -1)
                # 提取数据类
                data_class=$(echo "$h1_line" | grep -oE "<[a-z]+>" | sed 's/<//' | sed 's/>//' | head -1)
            fi

            # 如果没找到h1<...>类型,尝试直接查找private字段(如 private qx m;)
            if [ -z "$data_field" ]; then
                data_field=$(grep -oE "private [a-z]+ [a-z][0-9];" "$delegate_file" 2>/dev/null | grep -oE "[a-z][0-9];" | sed 's/;//' | head -1)
                if [ -n "$data_field" ]; then
                    data_class=$(grep -oE "private [a-z]+ $data_field;" "$delegate_file" 2>/dev/null | grep -oE "private [a-z]+" | sed 's/private //' | head -1)
                fi
            fi

            if [ -n "$data_field" ]; then
                # 提取数据类名
                data_class=$(grep -oE "h1<[a-z]+> $data_field" "$delegate_file" 2>/dev/null | grep -oE "<[a-z]+>" | sed 's/<//' | sed 's/>//' | head -1)

                # 如果h1方式没找到,尝试从private字段提取
                if [ -z "$data_class" ]; then
                    data_class=$(grep -oE "private [a-z]+ $data_field;" "$delegate_file" 2>/dev/null | grep -oE "private [a-z]+" | sed 's/private //' | head -1)
                fi

                    # 查找数据类文件
                    data_class_file=$(find "$SOURCES_DIR/com/qq/e/comm/plugin" -name "${data_class}.java" -type f 2>/dev/null | head -1)
                    if [ -f "$data_class_file" ]; then
                        # 查找数据类的父类
                        parent_class=$(grep -oE "extends [a-zA-Z0-9_]+" "$data_class_file" 2>/dev/null | sed 's/extends //' | head -1)
                        if [ -z "$parent_class" ]; then
                            parent_class="Unknown"
                        fi

                        # 查找父类的JSON字段
                        json_field="Unknown"
                        parent_class_file=$(find "$SOURCES_DIR/com/qq/e/comm/plugin" -name "${parent_class}.java" -type f 2>/dev/null | head -1)
                        if [ -f "$parent_class_file" ]; then
                        json_field=$(grep -oE "protected (JSONObject|Map|HashMap|Bundle) [A-Za-z0-9_]+" "$parent_class_file" 2>/dev/null | grep -oE "[A-Za-z0-9_]+$" | head -1)
                        if [ -z "$json_field" ]; then
                            json_field=$(grep -oE "private (JSONObject|Map|HashMap|Bundle) [A-Za-z0-9_]+" "$parent_class_file" 2>/dev/null | grep -oE "[A-Za-z0-9_]+$" | head -1)
                        fi
                    fi

                    # 保存详细信息
                    echo "$ad_name:$data_class" >> "$TEMP_AD_DATA_FILE"
                    echo "$ad_name|$impl_class|$delegate_class.$data_field|$data_class|$parent_class|$json_field" >> "$TEMP_AD_DETAILS_FILE"
                else
                    echo "$ad_name:未找到数据类" >> "$TEMP_AD_DATA_FILE"
                    echo "$ad_name|$impl_class|Unknown|Unknown|Unknown|Unknown" >> "$TEMP_AD_DETAILS_FILE"
                fi
            else
                echo "$ad_name:未找到数据字段" >> "$TEMP_AD_DATA_FILE"
                echo "$ad_name|$impl_class|Unknown|Unknown|Unknown|Unknown" >> "$TEMP_AD_DETAILS_FILE"
            fi
        else
            echo "$ad_name:未找到delegate类" >> "$TEMP_AD_DATA_FILE"
            echo "$ad_name|$impl_class|Unknown|Unknown|Unknown|Unknown" >> "$TEMP_AD_DETAILS_FILE"
        fi
        else
            echo "$ad_name:未找到delegate字段" >> "$TEMP_AD_DATA_FILE"
            echo "$ad_name|$impl_class|Unknown|Unknown|Unknown|Unknown" >> "$TEMP_AD_DETAILS_FILE"
        fi
    else
        echo "$ad_name:未找到适配器类" >> "$TEMP_AD_DATA_FILE"
        echo "$ad_name|$impl_class|Unknown|Unknown|Unknown|Unknown" >> "$TEMP_AD_DETAILS_FILE"
    fi
done

# 步骤4: 生成分析报告
log_info "步骤4/5: 生成分析报告..."

OUTPUT_MD="analysis-result.md"

cat > "$OUTPUT_MD" << EOF
# GDT SDK 广告数据路径分析结果

## 基本信息

**SDK版本:** $(basename "$AAR_FILE" | grep -oE "[0-9]+\.[0-9]+\.[0-9]+" || echo "Unknown")
**分析时间:** $(date '+%Y-%m-%d %H:%M:%S')
**数据基类:** \`$BASE_CLASS\`

---

## 广告基础数据路径分析

EOF

# 生成各广告类型的分析结果
while IFS='|' read -r ad_name impl_class data_field data_class parent_class json_field; do
    echo "### $ad_name" >> "$OUTPUT_MD"
    echo "" >> "$OUTPUT_MD"

    # 内部实现类
    if [ "$impl_class" != "Unknown" ] && [ -f "$SOURCES_DIR/com/qq/e/comm/plugin/$impl_class.java" ]; then
        echo "**内部实现类:** \`com.qq.e.comm.plugin.$impl_class\`" >> "$OUTPUT_MD"
    else
        echo "**内部实现类:** \`com.qq.e.comm.plugin.$impl_class\` ⚠️ (未找到)" >> "$OUTPUT_MD"
    fi
    echo "" >> "$OUTPUT_MD"

    # 数据字段
    if [ "$data_field" != "Unknown" ] && [ -n "$data_field" ]; then
        echo "**数据字段名:** \`$data_field\` (private)" >> "$OUTPUT_MD"
    else
        echo "**数据字段名:** ⚠️ 未找到" >> "$OUTPUT_MD"
    fi
    echo "" >> "$OUTPUT_MD"

    # 数据类
    if [ "$data_class" != "Unknown" ] && [ -n "$data_class" ]; then
        echo "**数据类:** \`$data_class\`" >> "$OUTPUT_MD"
    else
        echo "**数据类:** ⚠️ 未找到" >> "$OUTPUT_MD"
    fi
    echo "" >> "$OUTPUT_MD"

    # 父类
    if [ "$parent_class" != "Unknown" ] && [ -n "$parent_class" ]; then
        echo "**父类:** \`$parent_class\`" >> "$OUTPUT_MD"
    else
        echo "**父类:** ⚠️ 未找到" >> "$OUTPUT_MD"
    fi
    echo "" >> "$OUTPUT_MD"

    # JSON字段
    if [ "$json_field" != "Unknown" ] && [ -n "$json_field" ]; then
        echo "**JSON字段:** \`$json_field\` (protected/parent)" >> "$OUTPUT_MD"
    else
        echo "**JSON字段:** ⚠️ 未找到" >> "$OUTPUT_MD"
    fi

    echo "" >> "$OUTPUT_MD"

    # 生成数据访问路径
    if [ "$data_field" != "Unknown" ] && [ "$json_field" != "Unknown" ]; then
        echo "**📍 数据访问路径:**" >> "$OUTPUT_MD"
        echo "\`\`\`" >> "$OUTPUT_MD"
        echo "$impl_class.\\$data_field → $data_class extends $parent_class.\\$json_field" >> "$OUTPUT_MD"
        echo "\`\`\`" >> "$OUTPUT_MD"
        echo "" >> "$OUTPUT_MD"
    fi

    echo "---" >> "$OUTPUT_MD"
    echo "" >> "$OUTPUT_MD"
done < "$TEMP_AD_DETAILS_FILE"

cat >> "$OUTPUT_MD" << 'EOF'

### 横幅广告 (Banner Ad)

**说明:** 横幅广告主要依赖第三方广告平台,数据访问取决于具体适配器实现。

**内部实现类:** `com.qq.e.comm.plugin.banner2.b`

---

## 广告数据路径总览表

|| 广告类型 | 内部实现类 | 数据类 | 反射路径 |
||---------|-----------|--------|---------|
EOF

# 生成路径表
while IFS='|' read -r ad_name impl_class data_field data_class parent_class json_field; do
    if [ "$data_field" != "Unknown" ] && [ "$data_class" != "Unknown" ] && [ "$parent_class" != "Unknown" ] && [ "$json_field" != "Unknown" ]; then
        echo "| **$ad_name** | \`$impl_class\` | \`$data_field\` | \`$data_class\` | \`$parent_class\` | \`$json_field\` |" >> "$OUTPUT_MD"
    else
        echo "| **$ad_name** | \`$impl_class\` | ⚠️ 未找到 | ⚠️ 未找到 | ⚠️ 未找到 | ⚠️ 未找到 |" >> "$OUTPUT_MD"
    fi
done < "$TEMP_AD_DETAILS_FILE"

cat >> "$OUTPUT_MD" << 'EOF'

---

## 广告基础信息放置路径

||| 文件类型 | 路径 | 说明 |
|||---------|------|------|
||| **反编译源码** | `output/aar_extracted/decompiled/sources/` | 反编译后的Java源码文件 |
||| **资源文件** | `output/aar_extracted/decompiled/resources/` | 原生库、assets等资源 |
||| **DEX文件** | `output/aar_extracted/decompiled/classes.dex` | 提取的DEX文件(用于字符串分析) |
||| **AAR解压目录** | `output/aar_extracted/` | AAR文件解压后的完整目录结构 |

### 目录说明

- **反编译源码**: 使用jadx反编译后的Java源码,可以查看所有类定义和实现
- **资源文件**: 包含.so库文件、assets资源等,存放在resources目录
- **DEX文件**: 提取classes.dex用于字符串搜索和补充分析

---

## 反射提取通用方法

如果找到了内部实现类和数据类,可以按照以下步骤提取广告数据:

```java
// 1. 获取内部实现类
Field implField = adObject.getClass().getDeclaredField("数据字段名");
implField.setAccessible(true);
Object dataObject = implField.get(adObject);

// 2. 获取数据类的M字段(JSON数据)
Field MField = dataObject.getClass().getSuperclass().getDeclaredField("M");
MField.setAccessible(true);
JSONObject jsonData = (JSONObject) MField.get(dataObject);
```

---

## 常见JSON字段

数据基类的 \`M\` 字段通常包含以下字段:

|| 字段 | 类型 | 说明 |
||------|------|------|
|| `title` | String | 广告标题 |
|| `desc` | String | 广告描述 |
|| `img` | String | 主图URL |
|| `img2` | String | 副图URL |
|| `img_list` | JSONArray | 图片列表 |
|| `video_url` | String | 视频文件URL |
|| `endcard` | String | 结尾卡片URL |
|| `ctatext` | String | CTA按钮文字 |
|| `pattern_type` | int | 广告模式类型 |
|| `card_show_time` | int | 卡片展示时长(ms) |

---

## 下一步

1. 查看各广告类型的内部实现类,确认数据字段名
2. 使用上述通用反射方法提取广告数据
3. 根据实际测试结果更新反射路径

EOF

log_info "分析报告生成完成"

# 清理临时文件
rm -f "$TEMP_AD_DATA_FILE"
rm -f "$TEMP_AD_DETAILS_FILE"

# 步骤5: 生成摘要
log_info "步骤5/5: 生成分析摘要..."

echo ""
echo "=========================================="
log_info "分析完成!"
echo "=========================================="
echo "输出目录: $OUTPUT_DIR"
echo "反编译源码: $SOURCES_DIR"
echo "资源文件: $RESOURCES_DIR"
echo "分析报告: $OUTPUT_MD"
echo ""
log_info "关键发现:"
if [ -n "$BASE_CLASS" ] && [ "$BASE_CLASS" != "Unknown" ]; then
    log_info "  - 数据基类: $BASE_CLASS"
fi
log_info "  - 找到 $(find "$SOURCES_DIR/com/qq/e/comm/plugin" -name "*.java" 2>/dev/null | wc -l | tr -d ' ') 个Java源文件"
log_info "  - JAR文件: $JAR_FILE"
echo ""
log_info "查看完整分析报告: cat $OUTPUT_MD"
echo "=========================================="
