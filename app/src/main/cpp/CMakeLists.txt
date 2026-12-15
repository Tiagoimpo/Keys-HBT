cmake_minimum_required(VERSION 3.22.1)
project(keyshbt_audio LANGUAGES C CXX)

find_package(oboe REQUIRED CONFIG)

set(TSF_HEADER "${CMAKE_CURRENT_SOURCE_DIR}/third_party/tsf.h")
if(NOT EXISTS "${TSF_HEADER}")
    message(STATUS "Downloading TinySoundFont tsf.h...")
    file(DOWNLOAD
        "https://raw.githubusercontent.com/schellingb/TinySoundFont/master/tsf.h"
        "${TSF_HEADER}"
        STATUS DOWNLOAD_STATUS
    )
    list(GET DOWNLOAD_STATUS 0 STATUS_CODE)
    if(NOT STATUS_CODE EQUAL 0)
        message(FATAL_ERROR "Failed to download TinySoundFont tsf.h")
    endif()
endif()

add_library(keyshbt_audio SHARED
    stage_engine.cpp
    jni_bridge.cpp
)

target_include_directories(keyshbt_audio PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}"
    "${CMAKE_CURRENT_SOURCE_DIR}/third_party"
)

target_compile_definitions(keyshbt_audio PRIVATE
    KEYS_HBT_HAS_TSF=1
)

target_link_libraries(keyshbt_audio
    oboe::oboe
    log
    android
)
