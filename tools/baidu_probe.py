#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""百度菜品识别接口探测脚本。

用途：
  用真实 API Key 调一次百度菜品识别，确认返回字段（尤其是 calorie / protein /
  carbohydrate / fat 是否存在），并把不含密钥的原始返回保存到 docs/v0.1/evidence。

用法：
  P:\\Python\\python.exe E:\\食刻\\tools\\baidu_probe.py --image E:\\食刻\\data\\probe\\demo.jpg

密钥文件（推荐，不要提交到 Git）：
  E:\\食刻\\.secrets\\baidu.env
    BAIDU_API_KEY=...
    BAIDU_SECRET_KEY=...

也可用环境变量 BAIDU_API_KEY / BAIDU_SECRET_KEY。
"""

from __future__ import annotations

import argparse
import base64
import hashlib
import json
import os
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime
from pathlib import Path

TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token"
DISH_URL = "https://aip.baidubce.com/rest/2.0/image-classify/v2/dish"


def load_env_file(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not path.exists():
        return values
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        if line.startswith("export "):
            line = line[len("export "):].strip()
        key, value = line.split("=", 1)
        key = key.strip()
        value = value.strip().strip('"').strip("'")
        if key:
            values[key] = value
    return values


def http_json(
    url: str,
    data: bytes | None = None,
    headers: dict[str, str] | None = None,
    timeout: int = 30,
) -> dict:
    request = urllib.request.Request(url, data=data, headers=headers or {}, method="POST" if data is not None else "GET")
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            body = response.read().decode("utf-8")
            return json.loads(body)
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code}: {body}") from exc
    except urllib.error.URLError as exc:
        raise RuntimeError(f"网络错误: {exc}") from exc


def get_access_token(api_key: str, secret_key: str) -> dict:
    query = urllib.parse.urlencode(
        {
            "grant_type": "client_credentials",
            "client_id": api_key,
            "client_secret": secret_key,
        }
    )
    url = f"{TOKEN_URL}?{query}"
    result = http_json(url, data=b"", headers={"Content-Type": "application/x-www-form-urlencoded"})
    if "access_token" not in result:
        raise RuntimeError(f"获取 access_token 失败: {result}")
    return result


def analyze_dish(access_token: str, image_bytes: bytes, top_num: int) -> dict:
    image_b64 = base64.b64encode(image_bytes).decode("ascii")
    payload = urllib.parse.urlencode(
        {
            "image": image_b64,
            "top_num": str(top_num),
        }
    ).encode("utf-8")
    url = f"{DISH_URL}?access_token={urllib.parse.quote(access_token)}"
    return http_json(url, data=payload, headers={"Content-Type": "application/x-www-form-urlencoded"})


def field_check(candidates: list[dict]) -> dict[str, bool]:
    keys: set[str] = set()
    for item in candidates:
        if isinstance(item, dict):
            keys.update(k.lower() for k in item.keys())
    return {
        "name": "name" in keys,
        "probability": "probability" in keys,
        "has_calorie": "has_calorie" in keys,
        "calorie": "calorie" in keys,
        "protein": any("protein" in k for k in keys),
        "carbohydrate": any("carb" in k for k in keys),
        "fat": any("fat" in k for k in keys),
    }


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")

    parser = argparse.ArgumentParser(description="百度菜品识别字段探测")
    parser.add_argument("--image", required=True, help="真实食物图片路径（JPEG/PNG/WebP）")
    parser.add_argument("--top-n", type=int, default=5, help="返回候选数量，1-5")
    parser.add_argument("--env-file", default=None, help="密钥文件路径；默认 E:\\食刻\\.secrets\\baidu.env")
    parser.add_argument("--output-dir", default=None, help="探测结果保存目录；默认 E:\\食刻\\docs\\v0.1\\evidence")
    args = parser.parse_args()

    project_root = Path(__file__).resolve().parent.parent
    env_file = Path(args.env_file) if args.env_file else project_root / ".secrets" / "baidu.env"
    image_path = Path(args.image)
    output_dir = Path(args.output_dir) if args.output_dir else project_root / "docs" / "v0.1" / "evidence"

    if not image_path.exists():
        print(f"[ERROR] 图片不存在: {image_path}")
        return 2
    if image_path.stat().st_size > 4 * 1024 * 1024:
        print("[WARN] 图片超过 4MB，百度接口可能拒绝；建议先压缩。")

    env_values = load_env_file(env_file)
    api_key = os.environ.get("BAIDU_API_KEY") or env_values.get("BAIDU_API_KEY", "")
    secret_key = os.environ.get("BAIDU_SECRET_KEY") or env_values.get("BAIDU_SECRET_KEY", "")
    if not api_key or not secret_key:
        print("[ERROR] 未找到 BAIDU_API_KEY / BAIDU_SECRET_KEY。")
        print(f"请创建并填写: {env_file}")
        print("格式:")
        print("  BAIDU_API_KEY=你的Key")
        print("  BAIDU_SECRET_KEY=你的Secret")
        return 2

    image_bytes = image_path.read_bytes()
    image_sha256 = hashlib.sha256(image_bytes).hexdigest()
    print(f"[INFO] 图片: {image_path.name} ({len(image_bytes)} bytes), sha256={image_sha256}")
    print(f"[INFO] 调用百度菜品识别，top_num={args.top_n} ...")

    token_data = get_access_token(api_key, secret_key)
    access_token = token_data["access_token"]
    print(f"[INFO] access_token 获取成功，有效期约 {token_data.get('expires_in', '?')} 秒")

    raw = analyze_dish(access_token, image_bytes, max(1, min(5, args.top_n)))
    candidates = raw.get("result") or []
    checks = field_check(candidates)

    print("\n=== FIELD CHECK ===")
    for key, present in checks.items():
        print(f"  {key:14s}: {'YES' if present else 'NO'}")

    print("\n=== CANDIDATES ===")
    if not candidates:
        print("  (无候选)")
    for idx, item in enumerate(candidates):
        print(f"  [{idx}] {json.dumps(item, ensure_ascii=False)}")

    print("\n=== RAW KEYS ===")
    for idx, item in enumerate(candidates):
        if isinstance(item, dict):
            print(f"  [{idx}] {sorted(item.keys())}")

    output_dir.mkdir(parents=True, exist_ok=True)
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    output_path = output_dir / f"baidu_probe_{timestamp}.json"
    record = {
        "probed_at": datetime.now().isoformat(timespec="seconds"),
        "image_file": image_path.name,
        "image_bytes": len(image_bytes),
        "image_sha256": image_sha256,
        "top_num": max(1, min(5, args.top_n)),
        "field_check": checks,
        "response": raw,
    }
    output_path.write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\n[OK] 原始返回已保存: {output_path}")
    print("[NOTE] 未保存 Key/Secret/access_token。请把此文件提交给数据验收组。")
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except KeyboardInterrupt:
        print("\n[INTERRUPTED]")
        raise SystemExit(130)
    except Exception as exc:  # noqa: BLE001
        print(f"\n[ERROR] {exc}")
        raise SystemExit(1)
