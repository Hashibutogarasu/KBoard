cmake_minimum_required(VERSION 3.22.1)
project(realtime C CXX)

set(CMAKE_BUILD_TYPE Release CACHE STRING "" FORCE)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)

add_subdirectory(llama.cpp)

add_library(realtime SHARED zenz_bridge.cpp)
target_link_libraries(realtime PRIVATE llama ggml)

if(NOT ANDROID)
    find_package(JNI REQUIRED)
    target_include_directories(realtime PRIVATE ${JNI_INCLUDE_DIRS})
    set(CMAKE_POSITION_INDEPENDENT_CODE ON)
    set_target_properties(llama ggml ggml-base ggml-cpu PROPERTIES POSITION_INDEPENDENT_CODE ON)
endif()
