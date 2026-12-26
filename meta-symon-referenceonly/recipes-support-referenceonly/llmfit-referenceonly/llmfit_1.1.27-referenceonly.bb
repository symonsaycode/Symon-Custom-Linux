SUMMARY = "Shows which language models fit this computer"
DESCRIPTION = "Looks at the graphics card, memory and processor, and estimates \
how large a model and context they can run."
HOMEPAGE = "https://github.com/AlexsJones/llmfit"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=0ef6df4fde5f3f8f5cdc3417ae511e43"

# This repository is private: git on the build host has to be logged in to GitHub.
SRC_URI = "git://github.com/symoneural/symon-llmfit.git;protocol=https;branch=main"
SRCREV = "9b1294ddf7cd54ab441f5395c013362f23d4f127"
require ${BPN}-crates.inc

# Compiles the terminal program. The desktop app in the same source is not part
# of a normal build, and the web page is a placeholder.
inherit cargo cargo-update-recipe-crates
