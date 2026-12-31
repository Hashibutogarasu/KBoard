cmake_minimum_required(VERSION 3.22.1)
project(shuntiime CXX)

set(CMAKE_BUILD_TYPE Release CACHE STRING "" FORCE)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(SHUNTI_ENGINE ${CMAKE_CURRENT_SOURCE_DIR}/../../../../../submodules/Japanese-IME-for-HarmonyOS-next/entry/src/main/cpp)

add_library(shuntiime SHARED
    shunti_bridge.cpp
    ${SHUNTI_ENGINE}/engine.cpp
    ${SHUNTI_ENGINE}/glide.cpp
    ${SHUNTI_ENGINE}/glide_nn.cpp)
target_include_directories(shuntiime PRIVATE ${SHUNTI_ENGINE})
target_compile_options(shuntiime PRIVATE -O3 -ffp-contract=fast -fno-math-errno)

find_package(Threads REQUIRED)
target_link_libraries(shuntiime PRIVATE Threads::Threads)

if(NOT ANDROID)
    find_package(JNI REQUIRED)
    target_include_directories(shuntiime PRIVATE ${JNI_INCLUDE_DIRS})
endif()
