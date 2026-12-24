/* Copyright (c) 2011 The WebM project authors. All Rights Reserved. */
/*  */
/* Use of this source code is governed by a BSD-style license */
/* that can be found in the LICENSE file in the root of the source */
/* tree. An additional intellectual property rights grant can be found */
/* in the file PATENTS.  All contributing project authors may */
/* be found in the AUTHORS file in the root of the source tree. */
#include "vpx/vpx_codec.h"
static const char* const cfg = "--target=armv7-linux-gcc --disable-vp8 --disable-vp9-encoder --enable-vp9-decoder --disable-runtime-cpu-detect --disable-examples --disable-tools --disable-docs --disable-unit-tests --disable-webm-io --disable-libyuv --disable-vp9-highbitdepth --disable-postproc --disable-vp9-postproc --enable-multithread --size-limit=2048x2048 --disable-install-docs --disable-install-bins --disable-install-libs --disable-debug-libs --enable-pic --extra-cflags=-std=gnu99";
const char *vpx_codec_build_config(void) {return cfg;}
