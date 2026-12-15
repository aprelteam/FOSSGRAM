# FOSSGRAM JavaScript plugin runtime.
#
# quickjs-ng (the TelegramMessenger/quickjs fork) is already vendored for the
# widget sandbox; the JavaScript plugin engine reuses the same hardened engine,
# shim and JNI layer, so the client ships exactly one QuickJS per ABI.
#
# A separate shared library is required: quickjs_jni.c installs JNI_OnLoad and
# tmessages.49 already owns one (and exports only its own symbols).
cmake_minimum_required(VERSION 3.16)

set(FOSSGRAM_QJS_DIR
        "${CMAKE_CURRENT_SOURCE_DIR}/../twidget/widget-sandbox/packages/ios/Sources/CQuickJS")

if(NOT EXISTS "${FOSSGRAM_QJS_DIR}/quickjs/quickjs.c")
    message(FATAL_ERROR
            "QuickJS sources not found at ${FOSSGRAM_QJS_DIR}/quickjs: "
            "run git submodule update --init --recursive (widget-sandbox + its quickjs)")
endif()

add_library(fossgram_qjs SHARED
        "${FOSSGRAM_QJS_DIR}/quickjs/quickjs.c"
        "${FOSSGRAM_QJS_DIR}/quickjs/dtoa.c"
        "${FOSSGRAM_QJS_DIR}/quickjs/libregexp.c"
        "${FOSSGRAM_QJS_DIR}/quickjs/libunicode.c"
        "${FOSSGRAM_QJS_DIR}/shim/qjs_shim.c"
        fossgram_qjs_jni.c)

target_include_directories(fossgram_qjs PRIVATE
        "${FOSSGRAM_QJS_DIR}/include"
        "${FOSSGRAM_QJS_DIR}/quickjs")

target_compile_definitions(fossgram_qjs PRIVATE _GNU_SOURCE QUICKJS_NG_BUILD)

# Always optimise the interpreter: an -O0 quickjs-ng spends ~10 KB of C stack per
# JS call and is several times slower. Target options come after the global
# CMAKE_C_FLAGS (-flto=full), so -O2 wins and the JIT-less engine stays cheap.
target_compile_options(fossgram_qjs PRIVATE
        -O2 -fvisibility=hidden -fno-strict-aliasing -Wno-unused-parameter)

target_link_options(fossgram_qjs PRIVATE
        -Wl,--gc-sections
        -Wl,-z,max-page-size=16384
        -Wl,-z,common-page-size=16384)

target_link_libraries(fossgram_qjs PRIVATE log m)
