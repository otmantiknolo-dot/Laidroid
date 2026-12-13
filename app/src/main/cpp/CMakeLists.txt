cmake_minimum_required(VERSION 3.22.1)
project("laidroid")

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(lailang SHARED
    lailang_src/lexer.cpp
    lailang_src/parser.cpp
    lailang_src/interpreter.cpp
    lailang_src/stdlib_web.cpp
    lailang_src/sqlaing.cpp
    lailang_src/stdlib_gfx_gpu.cpp
    lailang_src/stdlib_core_pro.cpp
    lailang_src/vm.cpp
    lailang_src/lailang_api.cpp
)
target_include_directories(lailang PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/lailang_src)

add_library(lailang_jni SHARED
    LailangBridge.cpp
)
target_include_directories(lailang_jni PRIVATE ${CMAKE_CURRENT_SOURCE_DIR}/lailang_src)
target_link_libraries(lailang_jni lailang log)
