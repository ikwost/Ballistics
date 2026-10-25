"""Independent point-mass numerical reference for the pinned math audit.

This solves the published G1/G7 Cd-vs-Mach model with SciPy DOP853 and a
Brent bore-angle root. It is model conformance evidence, not measured shooting
accuracy. It deliberately does not import or port BallisticSpec code.
"""

from __future__ import annotations

import hashlib
import json
import math
from pathlib import Path

import numpy as np
import scipy
from scipy.integrate import solve_ivp
from scipy.optimize import brentq


HERE = Path(__file__).resolve().parent
RHO = 1.225  # kg/m^3, fixed dry reference atmosphere
SOUND = 340.29  # m/s; this fixture does not change temperature with altitude
G = 9.80665  # m/s^2
BC_UNIT = 0.45359237 / (0.0254**2)  # lb/in^2 -> kg/m^2
SIGHT = 0.0381  # 1.5 in in metres
ZERO = 100.0  # m
RANGES = (25.0, 100.0, 300.0, 500.0, 1000.0, 1500.0)
CASES = (
    ("G1", 0.5, 800.0, RANGES),
    ("G7", 0.25, 800.0, RANGES),
    ("G1", 0.3, 400.0, (100.0, 300.0, 500.0)),
)


def table(model: str) -> tuple[np.ndarray, np.ndarray, str]:
    source = HERE / f"jbm_mc{model.lower()}.txt"
    raw = source.read_bytes()
    values = np.loadtxt(source)
    if values.ndim != 2 or values.shape[1] != 2 or not np.all(np.diff(values[:, 0]) > 0):
        raise ValueError(f"Malformed {model} table")
    return values[:, 0], values[:, 1], hashlib.sha256(raw).hexdigest()


def integrate(
    model: str, bc: float, muzzle_mps: float, angle_rad: float,
    max_range: float, rtol: float, atol: float, max_step: float,
) -> tuple[object, float]:
    mach, cd, _ = table(model)
    scalar = math.pi * RHO / (8.0 * BC_UNIT * bc)

    def derivative(_: float, state: np.ndarray) -> tuple[float, float, float, float]:
        _, _, vx, vy = state
        speed = math.hypot(vx, vy)
        drag = scalar * float(np.interp(speed / SOUND, mach, cd)) * speed
        return vx, vy, -drag * vx, -G - drag * vy

    def at_range(_: float, state: np.ndarray) -> float:
        return float(state[0] - max_range)

    at_range.terminal = True
    at_range.direction = 1
    initial = (0.0, -SIGHT, muzzle_mps * math.cos(angle_rad), muzzle_mps * math.sin(angle_rad))
    result = solve_ivp(
        derivative, (0.0, 30.0), initial, method="DOP853", events=at_range,
        dense_output=True, rtol=rtol, atol=atol, max_step=max_step,
    )
    if not result.success or len(result.t_events[0]) != 1:
        raise RuntimeError(f"{model} BC={bc} cannot reach {max_range} m: {result.message}")
    return result, float(result.t_events[0][0])


def fixture(model: str, bc: float, muzzle_mps: float, ranges: tuple[float, ...],
            rtol: float, atol: float, max_step: float) -> dict:
    def zero_height(angle: float) -> float:
        result, end = integrate(model, bc, muzzle_mps, angle, ZERO, rtol, atol, max_step)
        return float(result.sol(end)[1])

    angle = brentq(zero_height, -0.05, 0.15, xtol=1e-14, rtol=9e-16)
    result, end = integrate(model, bc, muzzle_mps, angle, max(ranges), rtol, atol, max_step)
    points = []
    for distance in ranges:
        timestamp = end if distance == max(ranges) else brentq(
            lambda t: float(result.sol(t)[0] - distance), 0.0, end, xtol=1e-13)
        _, y, vx, vy = result.sol(timestamp)
        points.append({
            "range_m": distance,
            "drop_m": float(y),
            "speed_mps": float(math.hypot(vx, vy)),
            "time_s": float(timestamp),
        })
    return {
        "model": model, "bc": bc, "muzzle_mps": muzzle_mps,
        "zero_m": ZERO, "sight_m": SIGHT, "bore_rad": angle,
        "zero_residual_m": zero_height(angle), "points": points,
    }


def main() -> None:
    ordinary = [fixture(*case, rtol=1e-10, atol=1e-11, max_step=0.005) for case in CASES]
    strict = [fixture(*case, rtol=1e-12, atol=1e-13, max_step=0.0025) for case in CASES]
    largest = {"drop_m": 0.0, "speed_mps": 0.0, "time_s": 0.0}
    for left, right in zip(ordinary, strict, strict=True):
        for p, q in zip(left["points"], right["points"], strict=True):
            for key in largest:
                largest[key] = max(largest[key], abs(p[key] - q[key]))
    print("convergence", largest)
    assert largest["drop_m"] < 1e-6
    assert largest["speed_mps"] < 1e-6
    assert largest["time_s"] < 1e-8
    output = {
        "source": "JBM BRL Cd-vs-Mach/NASA drag/Sierra conventional BC",
        "models": {model: table(model)[2] for model in ("G1", "G7")},
        "scipy": scipy.__version__, "numpy": np.__version__,
        "rtol": 1e-10, "atol": 1e-11, "max_step_s": 0.005,
        "strict_check": {"rtol": 1e-12, "atol": 1e-13, "max_step_s": 0.0025,
                         "max_abs_difference": largest},
        "cases": ordinary,
    }
    (HERE / "point_mass_fixture.json").write_text(
        json.dumps(output, indent=2) + "\n", encoding="utf-8", newline="\n")
    print(json.dumps({"cases": len(ordinary), "strict_difference": largest,
                      "scipy": scipy.__version__}))


if __name__ == "__main__":
    main()
