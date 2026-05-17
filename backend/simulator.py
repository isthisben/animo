#!/usr/bin/env python3
"""Fake-nurse simulator for the Animo backend.

Spins up N synthetic nurses on a shift and posts evolving HRV/stress windows,
so aggregation + the fireplace endpoint can be exercised without several real
phones. Each round it also polls the fireplace and prints the team fire state,
so you can watch the aggregate fire respond live.

Usage:
    python simulator.py                          # 4 nurses, 15s, demo shift
    python simulator.py --count 6 --interval 5
    python simulator.py --base-url http://192.168.1.50:8000 --duration 120

Pair a real phone with the same shift and it joins the same aggregate.
"""
from __future__ import annotations

import argparse
import random
import time
import uuid
from datetime import datetime, timezone

import httpx

FIRST_NAMES = [
    "Sarah", "Mateo", "Priya", "Jonah", "Lena", "Omar",
    "Ava", "Kwame", "Noor", "Finn", "Yuki", "Diego",
]


def _clamp(value: float, lo: float, hi: float) -> float:
    return max(lo, min(hi, value))


class FakeNurse:
    """One synthetic nurse doing a slow random walk around a personal stress
    centre. Derived HRV/HR values move inversely with stress, like real data.
    """

    def __init__(self, name: str) -> None:
        self.user_id = str(uuid.uuid4())
        self.name = name
        self.session_id: str | None = None
        self.base_stress = random.uniform(30.0, 62.0)
        self.last_stress = int(round(self.base_stress))

    def next_sample(self) -> dict:
        # Slow random walk of the personal centre + per-reading noise.
        self.base_stress = _clamp(
            self.base_stress + random.uniform(-4.0, 4.0), 12.0, 88.0
        )
        stress = int(round(_clamp(
            self.base_stress + random.uniform(-6.0, 6.0), 0, 100
        )))
        self.last_stress = stress

        rmssd = _clamp(72.0 - stress * 0.55 + random.uniform(-6, 6), 11.0, 95.0)
        sdnn = _clamp(rmssd * 1.3 + random.uniform(-5, 5), 12.0, 130.0)
        heart_rate = int(round(_clamp(
            60 + stress * 0.45 + random.uniform(-4, 4), 48, 120
        )))
        signal_quality = round(
            _clamp(0.93 - random.uniform(0.0, 0.18), 0.55, 0.99), 2
        )

        return {
            "timestamp": datetime.now(timezone.utc).isoformat(),
            "rmssd": round(rmssd, 1),
            "sdnn": round(sdnn, 1),
            "heart_rate": heart_rate,
            "stress_score": stress,
            "signal_quality": signal_quality,
        }


def _make_names(count: int) -> list[str]:
    if count <= len(FIRST_NAMES):
        return random.sample(FIRST_NAMES, count)
    names = list(FIRST_NAMES)
    for i in range(count - len(FIRST_NAMES)):
        names.append(f"{FIRST_NAMES[i % len(FIRST_NAMES)]}-{i + 2}")
    return names


def _fire_bar(level: int) -> str:
    return "#" * level + "." * (4 - level)


def _print_round(round_n: int, nurses: list[FakeNurse], fire: dict) -> None:
    privacy = fire.get("privacy_state", "?")
    level = fire.get("fire_level", 0)
    team = fire.get("team_stress_score")
    team_str = f"{team:>3}" if team is not None else " --"
    line = (
        f"round {round_n:>3}  "
        f"fire {_fire_bar(level)} L{level}  "
        f"team {team_str}  "
        f"active {fire.get('active_nurses', 0)}/{len(nurses)}  "
        f"bri {fire.get('brightness', 0):.2f}  "
        f"spd {fire.get('animation_speed', 0):.2f}  "
        f"[{privacy}]"
    )
    print(line)
    detail = "   ".join(f"{n.name} {n.last_stress:>3}" for n in nurses)
    print(f"          nurses: {detail}")


def _parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description="Animo fake-nurse simulator")
    p.add_argument("--count", type=int, default=4,
                   help="number of fake nurses (default: 4)")
    p.add_argument("--interval", type=float, default=15.0,
                   help="seconds between metric posts (default: 15)")
    p.add_argument("--base-url", default="http://localhost:8000",
                   help="backend base URL (default: http://localhost:8000)")
    p.add_argument("--shift", default="demo",
                   help="shift id, UUID or 'demo' (default: demo)")
    p.add_argument("--duration", type=float, default=0.0,
                   help="stop after N seconds (default: run until Ctrl+C)")
    return p.parse_args()


def main() -> int:
    args = _parse_args()
    if args.count < 1:
        print("--count must be >= 1")
        return 2

    base = args.base_url.rstrip("/")
    client = httpx.Client(base_url=base, timeout=10.0)

    try:
        client.get("/health").raise_for_status()
    except Exception as exc:  # noqa: BLE001 - friendly top-level message
        print(f"[x] backend not reachable at {base} - is it running? ({exc})")
        client.close()
        return 1
    print(f"[ok] backend healthy at {base}")

    nurses = [FakeNurse(name) for name in _make_names(args.count)]
    for nurse in nurses:
        try:
            client.post(
                f"/api/shifts/{args.shift}/join",
                json={"user_id": nurse.user_id, "name": nurse.name},
            ).raise_for_status()
            resp = client.post("/api/sessions", json={
                "user_id": nurse.user_id,
                "shift_id": args.shift,
                "device_id": f"SIM-{nurse.user_id[:6].upper()}",
            })
            resp.raise_for_status()
            nurse.session_id = resp.json()["session_id"]
        except Exception as exc:  # noqa: BLE001
            print(f"[x] failed to set up nurse {nurse.name}: {exc}")
            client.close()
            return 1
    print(f"[ok] {len(nurses)} fake nurses joined shift '{args.shift}' - "
          f"posting every {args.interval:g}s (Ctrl+C to stop)\n")

    started = time.time()
    round_n = 0
    try:
        while True:
            round_n += 1
            for nurse in nurses:
                try:
                    client.post(
                        f"/api/sessions/{nurse.session_id}/metrics",
                        json={"samples": [nurse.next_sample()]},
                    ).raise_for_status()
                except Exception as exc:  # noqa: BLE001
                    print(f"  ! upload failed for {nurse.name}: {exc}")

            try:
                fire = client.get(f"/api/fireplace/{args.shift}/state").json()
                _print_round(round_n, nurses, fire)
            except Exception as exc:  # noqa: BLE001
                print(f"  ! fireplace poll failed: {exc}")

            if args.duration and time.time() - started >= args.duration:
                print("\n[ok] duration reached - simulator stopping")
                break
            time.sleep(args.interval)
    except KeyboardInterrupt:
        print("\n[ok] simulator stopped")
    finally:
        client.close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
