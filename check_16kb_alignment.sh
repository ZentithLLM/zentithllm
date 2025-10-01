#!/bin/bash

# Verify 16KB Page Size Alignment for Android Native Libraries
# This script checks if .so files are properly aligned to 16KB boundaries

echo "=== Android Native Library 16KB Alignment Checker ==="
echo ""

# Function to check alignment of a single file
check_alignment() {
    local file="$1"
    local filename=$(basename "$file")
    
    if [[ ! -f "$file" ]]; then
        echo "❌ File not found: $file"
        return 1
    fi
    
    echo "Checking: $filename"
    
    # Use readelf to check ELF headers and sections
    if command -v readelf >/dev/null 2>&1; then
        echo "  📊 ELF Analysis:"
        
        # Check program headers for LOAD segments
        local load_segments=$(readelf -l "$file" 2>/dev/null | grep LOAD)
        if [[ -n "$load_segments" ]]; then
            echo "$load_segments" | while IFS= read -r segment; do
                local vaddr=$(echo "$segment" | awk '{print $3}')
                local align=$(echo "$segment" | awk '{print $NF}')
                
                # Convert hex to decimal for alignment check
                if [[ "$align" == "0x4000" ]] || [[ "$align" == "16384" ]] || [[ "$align" == "0x10000" ]]; then
                    echo "    ✅ LOAD segment aligned to 16KB (${align})"
                else
                    echo "    ⚠️  LOAD segment alignment: ${align} (may not be 16KB)"
                fi
            done
        fi
        
        # Check section headers
        echo "  📋 Section Analysis:"
        readelf -S "$file" 2>/dev/null | grep -E "\.(text|data|rodata|bss)" | while IFS= read -r section; do
            local addr=$(echo "$section" | awk '{print $4}')
            local align=$(echo "$section" | awk '{print $NF}')
            local name=$(echo "$section" | awk '{print $2}')
            
            if [[ "$align" -ge "16384" ]] 2>/dev/null; then
                echo "    ✅ Section $name: alignment ${align} >= 16KB"
            else
                echo "    📝 Section $name: alignment ${align}"
            fi
        done
    else
        echo "  ⚠️  readelf not available, skipping detailed analysis"
    fi
    
    # Check file size alignment
    local size=$(stat -f%z "$file" 2>/dev/null || stat -c%s "$file" 2>/dev/null)
    if [[ -n "$size" ]]; then
        local remainder=$((size % 16384))
        if [[ $remainder -eq 0 ]]; then
            echo "  ✅ File size: ${size} bytes (16KB aligned)"
        else
            echo "  📝 File size: ${size} bytes (${remainder} bytes past 16KB boundary)"
        fi
    fi
    
    echo ""
}

# Check build output directories
echo "🔍 Scanning for native libraries..."
echo ""

# Check APK build output
if [[ -d "app/build/intermediates/merged_native_libs" ]]; then
    echo "📦 Checking APK native libraries:"
    find app/build/intermediates/merged_native_libs -name "*.so" | while read -r sofile; do
        check_alignment "$sofile"
    done
fi

# Check llama module output
if [[ -d "llama/build/intermediates/cmake" ]]; then
    echo "🦙 Checking LLAMA module libraries:"
    find llama/build/intermediates/cmake -name "*.so" | while read -r sofile; do
        check_alignment "$sofile"
    done
fi

# Check any other .so files in build directories
echo "🔎 Checking other build outputs:"
find . -name "build" -type d | while read -r builddir; do
    find "$builddir" -name "*.so" 2>/dev/null | while read -r sofile; do
        if [[ ! "$sofile" =~ (merged_native_libs|llama/build/intermediates/cmake) ]]; then
            check_alignment "$sofile"
        fi
    done
done

echo "=== Alignment Check Complete ==="
echo ""
echo "📋 Summary:"
echo "   ✅ = Properly aligned to 16KB"
echo "   ⚠️  = May need attention"
echo "   📝 = Informational"
echo "   ❌ = Error or not found"
echo ""
echo "💡 To rebuild with 16KB alignment, run:"
echo "   ./gradlew clean"
echo "   ./gradlew assembleRelease"