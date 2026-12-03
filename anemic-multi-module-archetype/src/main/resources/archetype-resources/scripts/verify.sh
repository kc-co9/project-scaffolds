#!/usr/bin/env bash
# 用途：统一调用生成项目的轻量 Harness；模式与结果边界见 docs/references/HARNESS_GUIDE.md。
# 输入：模式，可选 module artifactId；输出：终端诊断及 .harness 下的本机证据；退出码透传。
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
exec python3 "$ROOT/scripts/harness.py" "$@"
