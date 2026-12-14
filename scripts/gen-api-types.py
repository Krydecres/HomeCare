#!/usr/bin/env python3
"""Sinh kiểu TypeScript cho web từ OpenAPI (springdoc) của các service (R-19, NM-0295).

Mỗi integration test Spring Boot có test `exportsOpenApi` ghi spec vào backend/<service>/target/openapi/<service>.json.
Script này gộp các spec đó (bỏ đường dẫn /internal/**, không bao giờ gọi từ trình duyệt) cùng phần của api-gateway,
rồi chạy openapi-typescript → frontend/src/shared/api/schema.d.ts.

Cách chạy (từ gốc repo, sau khi chạy test backend):
    python scripts/gen-api-types.py
"""
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT_JSON = ROOT / "backend" / "target" / "openapi-merged.json"
OUT_TS = ROOT / "frontend" / "src" / "shared" / "api" / "schema.d.ts"

# api-gateway (BFF) endpoints: its WebMvc context needs Redis + Keycloak, so its two JSON endpoints are declared here
# exactly as SessionController / WsTicketController return them (API-SV01-003, API-SV01-004).
GATEWAY = {
    "paths": {
        "/api/v1/me/session": {
            "get": {
                "summary": "Thông tin phiên đăng nhập hiện tại",
                "operationId": "getSession",
                "responses": {"200": {"description": "OK", "content": {"application/json": {
                    "schema": {"$ref": "#/components/schemas/SessionResponse"}}}}},
            }
        },
        "/api/v1/me/ws-ticket": {
            "get": {
                "summary": "Vé dùng 1 lần để mở WebSocket /ws",
                "operationId": "getWsTicket",
                "responses": {"200": {"description": "OK", "content": {"application/json": {
                    "schema": {"$ref": "#/components/schemas/WsTicketResponse"}}}}},
            }
        },
    },
    "schemas": {
        "SessionResponse": {"type": "object", "properties": {
            "accountId": {"type": "string"}, "fullName": {"type": "string"},
            "roles": {"type": "array", "items": {"type": "string"}},
            "partnerOrgId": {"type": "string"}, "csrfToken": {"type": "string"}}},
        "WsTicketResponse": {"type": "object", "properties": {
            "ticket": {"type": "string"}, "expiresInSeconds": {"type": "integer", "format": "int64"}}},
    },
}


def main() -> int:
    specs = sorted((ROOT / "backend").glob("*/target/openapi/*.json"))
    if not specs:
        print("Không thấy spec nào: chạy test backend trước (mvn install).")
        return 1
    merged = {"openapi": "3.1.0", "info": {"title": "HomeCare API", "version": "v1"},
              "paths": dict(GATEWAY["paths"]), "components": {"schemas": dict(GATEWAY["schemas"])}}
    for spec_file in specs:
        spec = json.loads(spec_file.read_text(encoding="utf-8"))
        for path, ops in spec.get("paths", {}).items():
            if path.startswith("/internal/"):
                continue
            merged["paths"].setdefault(path, {}).update(ops)
        for name, schema in spec.get("components", {}).get("schemas", {}).items():
            existing = merged["components"]["schemas"].get(name)
            if existing is not None and existing != schema:
                print(f"[gen-api-types] CẢNH BÁO: schema '{name}' khác nhau giữa các service ({spec_file.name})")
            merged["components"]["schemas"][name] = schema
        print(f"  + {spec_file.relative_to(ROOT)}")
    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(merged, ensure_ascii=False, indent=1), encoding="utf-8")
    cmd = ["npx", "-y", "openapi-typescript@7.13.0", str(OUT_JSON), "-o", str(OUT_TS)]
    return subprocess.call(cmd, shell=sys.platform == "win32", cwd=ROOT / "frontend")


if __name__ == "__main__":
    sys.exit(main())
