#!/bin/sh
set -e
node android/tools/smoke.mjs android/app/build/outputs/apk/debug/app-debug.apk
