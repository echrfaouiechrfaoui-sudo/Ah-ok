cmake_minimum_required(VERSION 3.22)
project(ffb)

add_library(ffb_shm SHARED ffb_shm_jni.cpp)
target_link_libraries(ffb_shm android log)

add_executable(ffb_daemon ffb_daemon.cpp)
set_target_properties(ffb_daemon PROPERTIES
    PREFIX "lib"
    SUFFIX ".so"
    OUTPUT_NAME "ffb_daemon")
target_link_libraries(ffb_daemon log)
