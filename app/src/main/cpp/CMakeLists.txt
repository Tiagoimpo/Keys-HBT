cmake_minimum_required(VERSION 3.22.1)
project(keyshbt_audio LANGUAGES C CXX)

find_package(oboe REQUIRED CONFIG)

set(FLUIDSYNTH_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/third_party/fluidsynth")
set(FLUIDSYNTH_LIB_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}")

if(NOT EXISTS "${FLUIDSYNTH_LIB_DIR}/libfluidsynth.so")
    message(FATAL_ERROR "FluidSynth Android libraries are missing. Run the install step in .github/workflows/build-apk.yml.")
endif()

set(FLUIDSYNTH_SHARED_LIBS
    FLAC
    fluidsynth
    fluidsynth-assetloader
    oboe
    ogg
    opus
    sndfile
    vorbis
    vorbisenc
    vorbisfile
)

foreach(FS_LIB IN LISTS FLUIDSYNTH_SHARED_LIBS)
    string(REPLACE "-" "_" FS_TARGET "${FS_LIB}")
    add_library("${FS_TARGET}" SHARED IMPORTED)
    set_target_properties("${FS_TARGET}" PROPERTIES
        IMPORTED_LOCATION "${FLUIDSYNTH_LIB_DIR}/lib${FS_LIB}.so"
    )
endforeach()

add_library(keyshbt_audio SHARED
    stage_engine.cpp
    jni_bridge.cpp
    fluidsynth_probe.cpp
)

target_include_directories(keyshbt_audio PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party"
    "${FLUIDSYNTH_ROOT}"
)

target_compile_definitions(keyshbt_audio PRIVATE
    KEYS_HBT_HAS_TSF=1
    KEYS_HBT_HAS_FLUIDSYNTH=1
)

target_link_libraries(keyshbt_audio PRIVATE
    oboe::oboe
    fluidsynth
    fluidsynth_assetloader
    FLAC
    oboe
    ogg
    opus
    sndfile
    vorbis
    vorbisenc
    vorbisfile
    log
    android
)
