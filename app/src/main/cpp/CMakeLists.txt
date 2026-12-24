cmake_minimum_required(VERSION 3.22.1)

project(alan_oob C)

add_library(
    alan-oob
    SHARED
    alan_oob.c
)

target_compile_features(alan-oob PRIVATE c_std_11)

target_compile_options(
    alan-oob
    PRIVATE
    -Wall
    -Wextra
    -Werror=return-type
)
