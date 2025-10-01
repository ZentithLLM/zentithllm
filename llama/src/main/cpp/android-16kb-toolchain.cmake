# Android NDK Toolchain with 16KB Page Size Alignment
# This toolchain ensures all native libraries are aligned to 16KB page boundaries
# for optimal performance on modern Android devices

# Set the target system
set(CMAKE_SYSTEM_NAME Android)

# Force 16KB page size alignment for all libraries
set(CMAKE_SHARED_LINKER_FLAGS_INIT "-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384")
set(CMAKE_EXE_LINKER_FLAGS_INIT "-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384")
set(CMAKE_MODULE_LINKER_FLAGS_INIT "-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384")

# Additional optimizations for Android
set(CMAKE_SHARED_LINKER_FLAGS_INIT "${CMAKE_SHARED_LINKER_FLAGS_INIT} -Wl,--hash-style=gnu")
set(CMAKE_SHARED_LINKER_FLAGS_INIT "${CMAKE_SHARED_LINKER_FLAGS_INIT} -Wl,--build-id=sha1")
set(CMAKE_SHARED_LINKER_FLAGS_INIT "${CMAKE_SHARED_LINKER_FLAGS_INIT} -Wl,--warn-shared-textrel")

# Function alignment for better cache performance
set(CMAKE_C_FLAGS_INIT "-falign-functions=16384")
set(CMAKE_CXX_FLAGS_INIT "-falign-functions=16384")

# Optimization flags
set(CMAKE_C_FLAGS_RELEASE_INIT "-O3 -DNDEBUG")
set(CMAKE_CXX_FLAGS_RELEASE_INIT "-O3 -DNDEBUG")

# Function to apply 16KB alignment to a target
function(apply_16kb_alignment target_name)
    if(TARGET ${target_name})
        set_target_properties(${target_name} PROPERTIES
            LINK_FLAGS "-Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384"
        )
        target_compile_options(${target_name} PRIVATE -falign-functions=16384)
    endif()
endfunction()

# Macro to apply alignment to all targets in a directory
macro(apply_16kb_alignment_to_all_targets)
    get_property(all_targets DIRECTORY ${CMAKE_CURRENT_SOURCE_DIR} PROPERTY BUILDSYSTEM_TARGETS)
    foreach(target IN LISTS all_targets)
        apply_16kb_alignment(${target})
    endforeach()
endmacro()