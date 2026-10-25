"""Independent six-state numerical fixture for humid/windy Sniper Mode integration.

This uses published G1 Cd nodes, the conventional BC force law, an ideal
dry/vapor mixture with the stated Magnus approximation, and DOP853 with an
event/root crossing. It does not import BallisticSpec. Numerical agreement is
point-mass model conformance, not measured shot accuracy or validation of
empirical spin drift, aerodynamic jump, or reticle corrections.
"""

from __future__ import annotations

import hashlib
import json
import math
import platform
from pathlib import Path

import numpy as np
import scipy
from scipy.integrate import solve_ivp
from scipy.optimize import brentq

HERE = Path(__file__).resolve().parent
DATA = HERE / "jbm_mcg1.txt"
RAW = DATA.read_bytes()
G1_SHA256 = "0e40f44240abc62427065d5bf2db67fe4522a093e8a9a6c839f2acc930074635"
assert hashlib.sha256(RAW).hexdigest() == G1_SHA256
MACH, CD = np.loadtxt(DATA).T
assert len(MACH) == 79 and np.all(np.diff(MACH) > 0)

G = 9.80665
OMEGA_EARTH = 7.2921159e-5
BC_SI_PER_LB_IN2 = 0.45359237 / 0.0254**2
BC = 0.5
MUZZLE = 800.0
SIGHT = 0.0381
ZERO = 100.0
MASS_KG = 168.0 * 0.00006479891

# Output tolerances were fixed before comparing to application values.
TOLERANCES = {
    "drop_m": {"absolute": 0.002, "relative": 2e-5},
    "speed_mps": {"absolute": 0.02, "relative": 2e-5},
    "time_s": {"absolute": 0.00002, "relative": 1e-5},
    "mach": {"absolute": 0.0001, "relative": 2e-5},
    "energy_j": {"absolute": 0.15, "relative": 4e-5},
}


def atmosphere(pressure_hpa: float, temp_c: float, humidity_percent: float) -> tuple[float, float]:
    """Ideal mixture with Magnus-Tetens vapor pressure; not CIPM metrology."""
    kelvin = temp_c + 273.15
    vapor_hpa = humidity_percent / 100.0 * 6.1078 * 10 ** (7.5 * temp_c / (temp_c + 237.3))
    dry_hpa = pressure_hpa - vapor_hpa
    density = 100.0 / kelvin * (dry_hpa / 287.058 + vapor_hpa / 461.495)
    sound = 20.047 * math.sqrt(kelvin) * math.sqrt(1.0 + 0.3192 * vapor_hpa / pressure_hpa)
    return density, sound


def solve_to_range(
    range_m: float, angle_rad: float, rho: float, sound: float,
    wind_xyz: tuple[float, float, float], omega_xyz: tuple[float, float, float],
    rtol: float, atol: float, max_step: float,
) -> tuple[np.ndarray, float]:
    wind = np.asarray(wind_xyz, dtype=float)
    omega = np.asarray(omega_xyz, dtype=float)
    drag_scale = math.pi * rho / (8.0 * BC_SI_PER_LB_IN2 * BC)

    def derivative(_: float, state: np.ndarray) -> np.ndarray:
        velocity = state[3:6]
        relative = velocity - wind
        relative_speed = float(np.linalg.norm(relative))
        coefficient = float(np.interp(relative_speed / sound, MACH, CD))
        drag = -drag_scale * coefficient * relative_speed * relative
        coriolis = -2.0 * np.cross(omega, velocity)
        return np.r_[velocity, drag + coriolis + np.array((0.0, -G, 0.0))]

    def crossing(_: float, state: np.ndarray) -> float:
        return float(state[0] - range_m)

    crossing.terminal = True
    crossing.direction = 1
    initial = np.array((0.0, -SIGHT, 0.0,
                        MUZZLE * math.cos(angle_rad), MUZZLE * math.sin(angle_rad), 0.0))
    result = solve_ivp(
        derivative, (0.0, 10.0), initial, method="DOP853", events=crossing,
        rtol=rtol, atol=atol, max_step=max_step,
    )
    if not result.success or len(result.t_events[0]) != 1:
        raise RuntimeError(f"Range {range_m} m not crossed in 10 s: {result.message}")
    return result.y_events[0][0], float(result.t_events[0][0])


def compute(rtol: float, atol: float, max_step: float) -> dict:
    def zero_error(angle: float) -> float:
        state, _ = solve_to_range(
            ZERO, angle, 1.225, 340.29, (0.0, 0.0, 0.0), (0.0, 0.0, 0.0),
            rtol, atol, max_step,
        )
        return float(state[1])

    angle = brentq(zero_error, -0.05, 0.15, xtol=1e-14, rtol=9e-16)
    scenarios = (
        ("humid_800m", 800.0, 1013.25, 30.0, 100.0, (0.0, 0.0, 0.0)),
        ("clock9_crosswind_1000m", 1000.0, 1013.25, 15.0, 50.0, (0.0, 0.0, 30.0)),
        ("clock3_crosswind_1000m", 1000.0, 1013.25, 15.0, 50.0, (0.0, 0.0, -30.0)),
    )
    output = []
    # Latitude 0, azimuth 0, level look: x forward/north, y up, z right/east.
    omega = (OMEGA_EARTH, 0.0, 0.0)
    for name, range_m, pressure, temperature, humidity, wind in scenarios:
        rho, sound = atmosphere(pressure, temperature, humidity)
        state, time_s = solve_to_range(range_m, angle, rho, sound, wind, omega,
                                       rtol, atol, max_step)
        speed = float(np.linalg.norm(state[3:6]))
        air_relative_speed = float(np.linalg.norm(state[3:6] - np.asarray(wind)))
        output.append({
            "name": name, "range_m": range_m,
            "pressure_hpa": pressure, "temperature_c": temperature,
            "humidity_percent": humidity, "wind_xyz_mps": wind,
            "omega_xyz_rad_s": omega,
            "rho_kg_m3": rho, "sound_mps": sound,
            "drop_m": float(state[1]), "lateral_m": float(state[2]),
            "vx_mps": float(state[3]), "vy_mps": float(state[4]),
            "vz_mps": float(state[5]), "speed_mps": speed,
            "air_relative_speed_mps": air_relative_speed,
            "time_s": time_s, "mach": air_relative_speed / sound,
            "ground_speed_sound_ratio": speed / sound,
            "energy_j": 0.5 * MASS_KG * speed**2,
        })
    return {"bore_rad": angle, "zero_residual_m": zero_error(angle), "cases": output}


def main() -> None:
    normal = compute(1e-10, 1e-11, 0.005)
    strict = compute(1e-12, 1e-13, 0.0025)
    keys = ("drop_m", "speed_mps", "air_relative_speed_mps", "time_s", "mach", "energy_j")
    delta = {key: max(abs(left[key] - right[key])
                      for left, right in zip(normal["cases"], strict["cases"], strict=True))
             for key in keys}
    assert delta["drop_m"] < 1e-6
    assert delta["speed_mps"] < 1e-6
    assert delta["air_relative_speed_mps"] < 1e-6
    assert delta["time_s"] < 1e-8
    assert delta["mach"] < 1e-8
    assert delta["energy_j"] < 1e-4
    output = {
        "source": "JBM BRL G1 Cd/NASA drag/Sierra conventional BC/ideal moist mixture/Magnus approximation",
        "jbm_g1_sha256": G1_SHA256,
        "python": platform.python_version(),
        "scipy": scipy.__version__, "numpy": np.__version__,
        "solver": "DOP853 event crossing and Brent dry SIMPLE zero",
        "coordinate_frame": "right-handed ground-fixed local: x forward/north, y up, z right/east; level look, latitude 0 degrees, azimuth 0 degrees",
        "sign_convention": "drop_m is signed terminal y relative to line of sight (negative below); positive lateral_m is right/east; wind_xyz_mps is air velocity in this frame",
        "velocity_convention": "drag Cd Mach argument and reported physical mach use projectile air-relative speed; speed_mps and energy_j use terminal ground-relative three-axis speed; ground_speed_sound_ratio is diagnostic only",
        "force_convention": "gravity is (0,-9.80665,0) m/s^2 and Coriolis acceleration is -2 Omega cross ground-relative projectile velocity",
        "zero_conditions": {"distance_m": ZERO, "sight_height_m": SIGHT,
                            "density_kg_m3": 1.225, "sound_mps": 340.29,
                            "wind_xyz_mps": (0.0, 0.0, 0.0),
                            "omega_xyz_rad_s": (0.0, 0.0, 0.0)},
        "projectile": {"drag_model": "G1", "bc_lb_per_in2": BC,
                        "mass_kg": MASS_KG, "muzzle_speed_mps": MUZZLE},
        "atmosphere_model": "ideal dry/vapor density with Rd=287.058, Rv=461.495 J/(kg K); Magnus-Tetens 6.1078*10^(7.5*T/(T+237.3)) hPa; sound=20.047*sqrt(K)*sqrt(1+0.3192*vapor_hPa/pressure_hPa), not CIPM metrology",
        "normal": {"rtol": 1e-10, "atol": 1e-11, "max_step_s": 0.005},
        "strict": {"rtol": 1e-12, "atol": 1e-13, "max_step_s": 0.0025,
                   "max_abs_difference": delta},
        "application_tolerances": TOLERANCES,
        **normal,
    }
    (HERE / "sniper_point_mass_fixture.json").write_text(
        json.dumps(output, indent=2) + "\n", encoding="utf-8", newline="\n"
    )
    print(json.dumps({"cases": len(normal["cases"]), "strict_difference": delta,
                      "bore_rad": normal["bore_rad"]}))


if __name__ == "__main__":
    main()
