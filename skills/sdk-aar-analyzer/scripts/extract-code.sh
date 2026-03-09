#!/bin/bash

# GDT SDK AAR Extraction and Decomilation Script
# Usage: ./extract-code.sh <aar-file>

set -e

if [ -z "$1" ]; then
    echo "Usage: $0 <aar-file>"
    echo "Example: $0 GDTSDK.unionNormal.4.670.1540.aar"
    exit 1
fi

AAR_FILE="$1"
AAR_NAME=$(basename "$AAR_FILE" .aar)
EXTRACT_DIR="output/aar_extracted/$AAR_NAME"

echo "📦 Extracting AAR file: $AAR_FILE"

# Create output directory
mkdir -p "$(dirname "$EXTRACT_DIR")"

# Extract AAR
echo "📂 Extracting to: $EXTRACT_DIR"
unzip -q "$AAR_FILE" -d "$EXTRACT_DIR"

echo "✅ AAR extraction complete"

# Decompile gdtadv2.jar
PLUGIN_JAR="$EXTRACT_DIR/assets/gdt_plugin/gdtadv2.jar"
DECOMPILED_DIR="$EXTRACT_DIR/assets/gdt_plugin/gdtadv2_decompiled"

if [ -f "$PLUGIN_JAR" ]; then
    echo "🔧 Decomiling plugin JAR: gdtadv2.jar"
    mkdir -p "$DECOMPILED_DIR/sources"

    # Use simple jar extraction (use JADX or Fernflower for better results)
    cd "$DECOMPILED_DIR"
    jar -xf "$PLUGIN_JAR"

    echo "✅ Plugin JAR decompilation complete"
    echo "📁 Decompiled sources: $DECOMPILED_DIR/sources"
else
    echo "⚠️  Plugin JAR not found: $PLUGIN_JAR"
fi

echo ""
echo "🎉 Extraction complete!"
echo ""
echo "Directory structure:"
echo "  - AAR contents: $EXTRACT_DIR"
echo "  - Public API: $EXTRACT_DIR/decompiled/sources"
echo "  - Internal plugin: $DECOMPILED_DIR/sources"
echo ""
echo "Next steps:"
echo "  1. Examine ad classes in: $EXTRACT_DIR/decompiled/sources/com/qq/e/ads/"
echo "  2. Find internal implementations in: $DECOMPILED_DIR/sources/com/qq/e/comm/plugin/"
echo "  3. Search for s4 data classes: find $DECOMPILED_DIR -name '*.java' | xargs grep 'extends s4'"
