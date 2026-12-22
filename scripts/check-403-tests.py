#!/usr/bin/env python3
"""Kiểm tra mọi endpoint có phân quyền role đều có test 403 (US-15-005, R-35).

Quét các @RestController trong backend/*/src/main/java:
- Bỏ qua endpoint permitAll() hoặc isAuthenticated() không giới hạn role.
- Với mỗi endpoint có hasRole(...) / hasAnyRole(...), kiểm tra các *SecurityTest.java của service
  có gọi tới đường dẫn endpoint đó và assert 403 (isForbidden).
"""
import argparse
import re
import sys
from pathlib import Path

IGNORED_SEGMENTS = {"api", "v1", "internal"}


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=".")
    args = ap.parse_args()

    backend_root = Path(args.root) / "backend"
    if not backend_root.is_dir():
        sys.exit(f"[check-403] Không tìm thấy thư mục backend ở {args.root}")

    missing: list[str] = []
    checked = 0

    for svc in sorted(backend_root.iterdir()):
        if not svc.is_dir() or svc.name.startswith(".") or svc.name.startswith("_"):
            continue
        ctrl_dir = svc / "src/main/java"
        test_dir = svc / "src/test/java"
        if not ctrl_dir.exists():
            continue

        sec_tests = [t for t in test_dir.rglob("*Test.java") if "Security" in t.name]
        sec_text = "\n".join(t.read_text(encoding="utf-8", errors="ignore") for t in sec_tests)
        has_forbidden_assert = "isForbidden" in sec_text

        for ctrl in sorted(ctrl_dir.rglob("*Controller.java")):
            txt = ctrl.read_text(encoding="utf-8", errors="ignore")
            m_cls = re.search(r'@RequestMapping\("([^"]+)"\)', txt)
            base = m_cls.group(1) if m_cls else ""
            cls_auth = re.search(r'@PreAuthorize\("([^"]+)"\)\s*(?:public\s+)?class\s+', txt)
            lines = txt.splitlines()

            for idx, ln in enumerate(lines):
                mm = re.search(r'@(Get|Post|Put|Patch|Delete)Mapping(?:\((?:value\s*=\s*)?"([^"]*)")?', ln)
                if not mm:
                    continue
                path = base + (mm.group(2) or "")
                ctx = "\n".join(lines[max(0, idx - 3) : min(len(lines), idx + 4)])
                ma = re.search(r'@PreAuthorize\("([^"]+)"\)', ctx)
                auth = ma.group(1) if ma else (cls_auth.group(1) if cls_auth else "")

                # Chỉ bắt buộc test 403 với endpoint có giới hạn role (hasRole / hasAnyRole)
                if "hasRole" not in auth and "hasAnyRole" not in auth:
                    continue
                checked += 1
                literal_segs = [
                    s for s in path.split("/") if s and not s.startswith("{") and s not in IGNORED_SEGMENTS
                ]
                covered = bool(sec_tests) and has_forbidden_assert and all(s in sec_text for s in literal_segs)
                if not covered:
                    missing.append(f"{svc.name}: {ctrl.name} -> {mm.group(1).upper()} {path} ({auth})")

    if missing:
        print("[check-403] LỖI — Các endpoint sau chưa có test 403 trong *SecurityTest.java:", file=sys.stderr)
        for item in missing:
            print(f"  - {item}", file=sys.stderr)
        return 1

    print(f"[check-403] OK — Đã kiểm tra {checked} endpoint có phân quyền role, tất cả đều có test 403.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
