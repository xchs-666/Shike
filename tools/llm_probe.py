#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""LLM 接口连通性探测脚本（OpenAI 兼容）。

读取 E:\\食刻\\.secrets\\llm.env，发一条最小对话请求，确认：
  - Base URL / API Key / Model 可调用；
  - 返回内容与 token 用量。

不会打印密钥；结果保存到 docs/v0.1/evidence/llm_probe_*.json。
"""

from __future__ import annotations

import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from datetime import datetime
from pathlib import Path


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


def post_json(url: str, api_key: str, payload: dict, timeout: int = 60) -> dict:
    body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
    request = urllib.request.Request(
        url,
        data=body,
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {api_key}",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return json.loads(response.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        error_body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code}: {error_body}") from exc
    except urllib.error.URLError as exc:
        raise RuntimeError(f"网络错误: {exc}") from exc


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")

    project_root = Path(__file__).resolve().parent.parent
    env_file = Path(os.environ.get("LLM_ENV_FILE", project_root / ".secrets" / "llm.env"))
    values = load_env_file(env_file)
    base_url = os.environ.get("LLM_BASE_URL") or values.get("LLM_BASE_URL", "")
    api_key = os.environ.get("LLM_API_KEY") or values.get("LLM_API_KEY", "")
    model = os.environ.get("LLM_MODEL") or values.get("LLM_MODEL", "")

    if not base_url or not api_key or not model:
        print("[ERROR] 缺少 LLM_BASE_URL / LLM_API_KEY / LLM_MODEL")
        print(f"请检查: {env_file}")
        return 2

    payload = {
        "model": model,
        "messages": [
            {"role": "system", "content": "你是接口连通性测试助手。"},
            {"role": "user", "content": "请只回复：OK"},
        ],
        "temperature": 0,
        "max_tokens": 16,
        "stream": False,
    }

    base = base_url.rstrip("/")
    candidates = [f"{base}/chat/completions"]
    if not base.endswith("/v1"):
        candidates.append(f"{base}/v1/chat/completions")

    last_error = None
    raw = None
    used_url = None
    for url in candidates:
        try:
            raw = post_json(url, api_key, payload)
            used_url = url
            break
        except RuntimeError as exc:
            last_error = exc
            # 404/405 时尝试下一个路径；其他错误直接失败
            if "HTTP 404" not in str(exc) and "HTTP 405" not in str(exc):
                break

    if raw is None:
        print(f"[ERROR] {last_error}")
        return 1

    choice = (raw.get("choices") or [{}])[0]
    message = (choice.get("message") or {})
    content = message.get("content", "")
    usage = raw.get("usage") or {}
    print(f"[OK] model={raw.get('model', model)}")
    print(f"[OK] endpoint_path={urllib.parse.urlparse(used_url).path}")
    print(f"[OK] reply={content!r}")
    print(f"[OK] usage={json.dumps(usage, ensure_ascii=False)}")

    evidence_dir = project_root / "docs" / "v0.1" / "evidence"
    evidence_dir.mkdir(parents=True, exist_ok=True)
    timestamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    output_path = evidence_dir / f"llm_probe_{timestamp}.json"
    record = {
        "probed_at": datetime.now().isoformat(timespec="seconds"),
        "model": raw.get("model", model),
        "endpoint_path": urllib.parse.urlparse(used_url).path,
        "request": payload,
        "response": raw,
    }
    output_path.write_text(json.dumps(record, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[OK] 已保存: {output_path}")
    print("[NOTE] 未保存 API Key。")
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
