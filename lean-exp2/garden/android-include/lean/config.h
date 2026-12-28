/*
Copyright (c) 2019 Microsoft Corporation. All rights reserved.
Released under Apache 2.0 license as described in the file LICENSE.

Author: Leonardo de Moura
*/
#pragma once
#include <lean/version.h>

/* Android build of the runtime: no mimalloc (USE_MIMALLOC=OFF).
   The official desktop toolchain defines LEAN_MIMALLOC here. Objects compiled
   with that header call mi_malloc_small, which the Android runtime does not have. */

#define LEAN_IS_STAGE0 0
