"""Independent G1/DOP853 zero-atmosphere reference; no application imports.

Published Cd/Mach nodes and the conventional BC drag force are solved with
separate zero/live atmospheres. Numerical conformance is not field accuracy.
The fixed-public-SIMPLE case is diagnostic only, not a new public policy.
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
ROOT = HERE.parents[3]
G = 9.80665
BC = 0.5
BC_SI = BC * 0.45359237 / 0.0254**2
MUZZLE = 800.0
MASS_KG = 168.0 * 0.00006479891
SIGHT = 0.0381
ZERO_RANGE = 300.0
LIVE_RANGE = 800.0
OMEGA = np.array((7.2921159e-5, 0.0, 0.0))
NORMAL = dict(rtol=1e-12, atol=1e-13, max_step=0.0025)
STRICT = dict(rtol=1e-13, atol=1e-14, max_step=0.00125)
ROOT_OPTIONS = dict(xtol=1e-14, rtol=9e-16)
PINS = {
    "docs/audits/math/reference/sniper_point_mass_reference.py": "76B4076740554DA26A7B849BCF6E2F97FC9846DECBA71391E07478F39BD1EE15",
    "docs/audits/math/reference/sniper_point_mass_fixture.json": "3F431D1DF00E5E0A597AF97D63A244A89DAD3610CFB53253E52A4100CF35021D",
    "docs/audits/math/reference/point_mass_reference.py": "D6C8FB3A72D19C265ECAF27AA5DFE99406E55E8F12752095FF8B19A0116894E6",
    "docs/audits/math/reference/point_mass_fixture.json": "7AB4C966EE1B85B1F30E3080949F53D1A0DEE5874470908BDF3C2027517C33D6",
    "docs/audits/math/reference/jbm_mcg1.txt": "0E40F44240ABC62427065D5BF2DB67FE4522A093E8A9A6C839F2ACC930074635",
    "core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt": "F86828BA65247E61250590743FD49D7469E621610436861FB8CD54EFFB6244CC",
    "core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt": "E91B312CDDAC5232562A22CFAF93719F0730F97B0D5BFDFEED221101B1748A81",
    "core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt": "EB0A399957C0FAAB60D2025D6291761657C60CA84F8A9FB7863A7DF7F1B5D0C0",
}
SOURCES = {
    "JBM_provenance": "https://jbmballistics.com/downloads.html",
    "G1_data": "https://jbmballistics.com/downloads/mcg1.txt",
    "NASA_drag": "https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/",
    "Sierra_BC": "https://www.sierrabullets.com/wp-content/uploads/2018/10/the_ballistic_coefficient.pdf",
    "Army_BC_equation9": "https://www.govinfo.gov/content/pkg/GOVPUB-D101-PURL-LPS124329/pdf/GOVPUB-D101-PURL-LPS124329.pdf",
    "SciPy_DOP853": "https://docs.scipy.org/doc/scipy/reference/generated/scipy.integrate.solve_ivp.html",
    "SciPy_Brent": "https://docs.scipy.org/doc/scipy/reference/generated/scipy.optimize.brentq.html",
}
REFERENCE_LIMITS = {
    "bore_rad": 1e-10, "zero_residual_m": 1e-8,
    "y_m": 1e-6, "z_m": 1e-6, "ground_speed_mps": 1e-6,
    "air_relative_speed_mps": 1e-6, "time_s": 1e-8,
    "mach": 1e-8, "energy_j": 1e-4,
}
APP_LIMITS_NOT_COMPARED = {
    "signed_y_m": {"absolute": 0.002, "relative": 2e-5},
    "speed_mps": {"absolute": 0.02, "relative": 2e-5},
    "time_s": {"absolute": 0.00002, "relative": 1e-5},
    "mach": {"absolute": 0.0001, "relative": 2e-5},
    "energy_j": {"absolute": 0.15, "relative": 4e-5},
    "elevation_mil_absolute": 0.003,
    "bore_rad_absolute": 3e-6,
    "zero_ordinate_m_absolute": 0.0005,
    "combination": "max(absolute, relative*abs(reference)); former bore1e-7 rad withdrawn",
}


def digest(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def verify_pins() -> dict:
    current = {path: digest(ROOT / path) for path in PINS}
    if current != PINS:
        raise RuntimeError("Protected old reference/application pin changed")
    return current


def dry_atmosphere(temp_c: float, pressure_hpa: float) -> tuple[float, float]:
    kelvin = temp_c + 273.15
    return 100.0 * pressure_hpa / (287.058 * kelvin), 20.047 * math.sqrt(kelvin)


def integrate(angle: float, distance: float, rho: float, sound: float,
              omega: np.ndarray, options: dict, mach: np.ndarray, cd: np.ndarray):
    drag_scale = math.pi * rho / (8.0 * BC_SI)

    def derivative(_time, state):
        velocity = state[3:]
        air_speed = float(np.linalg.norm(velocity))  # all declared winds are zero
        drag = -drag_scale * float(np.interp(air_speed / sound, mach, cd)) * air_speed * velocity
        acceleration = drag - 2.0 * np.cross(omega, velocity) + np.array((0.0, -G, 0.0))
        return np.concatenate((velocity, acceleration))

    def crossing(_time, state):
        return state[0] - distance

    crossing.terminal = True
    crossing.direction = 1
    initial = (0.0, -SIGHT, 0.0, MUZZLE * math.cos(angle), MUZZLE * math.sin(angle), 0.0)
    solution = solve_ivp(derivative, (0.0, 30.0), initial, method="DOP853",
                         events=crossing, **options)
    if not solution.success or len(solution.t_events[0]) != 1:
        raise RuntimeError("Independent trajectory did not reach declared range")
    state = solution.y_events[0][0]
    if not np.all(np.isfinite(state)):
        raise RuntimeError("Nonfinite independent terminal state")
    return state, float(solution.t_events[0][0])


def case(name: str, temp_c: float, pressure_hpa: float, diagnostic: bool,
         options: dict, mach: np.ndarray, cd: np.ndarray) -> dict:
    rho, sound = (1.225, 340.29) if diagnostic else dry_atmosphere(temp_c, pressure_hpa)
    live_rho, live_sound = dry_atmosphere(15.0, 1013.25)

    def ordinate(angle):
        state, _ = integrate(angle, ZERO_RANGE, rho, sound, np.zeros(3), options, mach, cd)
        return float(state[1])

    endpoints = (ordinate(-0.05), ordinate(0.15))
    if not endpoints[0] < 0.0 < endpoints[1]:
        raise RuntimeError("Independent zero bracket is unsupported")
    bore = brentq(ordinate, -0.05, 0.15, **ROOT_OPTIONS)
    residual = ordinate(bore)
    state, time = integrate(bore, LIVE_RANGE, live_rho, live_sound, OMEGA, options, mach, cd)
    x, y, z, vx, vy, vz = map(float, state)
    speed = math.sqrt(vx * vx + vy * vy + vz * vz)
    return {
        "id": name, "diagnostic_public_simple_only": diagnostic,
        "zero_temp_c": temp_c, "zero_pressure_hpa": pressure_hpa, "zero_rh_percent": 0.0,
        "zero_rho_kg_m3": rho, "zero_sound_mps": sound,
        "live_rho_kg_m3": live_rho, "live_sound_mps": live_sound,
        "zero_bracket_signed_ordinates_m": endpoints,
        "bore_rad": bore, "zero_residual_m": residual,
        "x_m": x, "y_m": y, "z_m": z, "vx_mps": vx, "vy_mps": vy, "vz_mps": vz,
        "time_s": time, "ground_speed_mps": speed, "air_relative_speed_mps": speed,
        "mach": speed / live_sound, "energy_j": 0.5 * MASS_KG * speed * speed,
        "application_mapping": {"linearDropCm": -100.0 * y,
                                "elevationMIL": 1000.0 * math.atan2(-y, LIVE_RANGE)},
    }


def main():
    before = verify_pins()
    data = np.loadtxt(HERE / "jbm_mcg1.txt")
    if data.shape != (79, 2) or not np.all(np.diff(data[:, 0]) > 0):
        raise RuntimeError("Published G1 table must have79 ordered Mach/Cd nodes")
    mach, cd = data.T
    inputs = [("zero_standard", 15.0, 1013.25, False),
              ("zero_low_pressure", 15.0, 650.0, False),
              ("zero_hot", 40.0, 1013.25, False),
              ("public_simple_diagnostic", 15.0, 1013.25, True)]
    normal = [case(*args, NORMAL, mach, cd) for args in inputs]
    strict = [case(*args, STRICT, mach, cd) for args in inputs]
    differences = {key: max(abs(a[key] - b[key]) for a, b in zip(normal, strict, strict=True))
                   for key in REFERENCE_LIMITS}
    violations = {key: value for key, value in differences.items() if value > REFERENCE_LIMITS[key]}
    residual_max = max(abs(c["zero_residual_m"]) for c in normal + strict)
    if residual_max > REFERENCE_LIMITS["zero_residual_m"]:
        violations["absolute_zero_residual_m"] = residual_max
    versions = {"python": platform.python_version(), "scipy": scipy.__version__,
                "numpy": np.__version__, "platform": platform.platform()}
    stdout = json.dumps({"cases": len(normal), "versions": versions,
                         "normal_strict_max_abs_difference": differences,
                         "max_absolute_zero_residual_m": residual_max, "violations": violations})
    print(stdout, flush=True)
    after = verify_pins()
    fixture = {
        "scope": "Independent G1 point-mass zero-atmosphere numerical reference; no app comparison/field certification",
        "frame": "right-handed x forward/north, y up, z right/east",
        "constants": {"g_m_s2": G, "bc_lb_in2": BC, "bc_kg_m2": BC_SI,
                      "zero_and_live_muzzle_mps": MUZZLE, "bullet_mass_grains": 168.0,
                      "bullet_mass_kg": MASS_KG, "sight_m": SIGHT,
                      "zero_range_m": ZERO_RANGE, "live_range_m": LIVE_RANGE,
                      "wind_xyz_mps": [0, 0, 0], "zero_omega_xyz_s_inverse": [0, 0, 0],
                      "live_omega_xyz_s_inverse": OMEGA.tolist(), "latitude_deg": 0,
                      "azimuth_deg": 0, "look_deg": 0, "cant_deg": 0, "target_speed_mps": 0,
                      "powder_sensitivity_fps_per_f": 0, "live_temp_c": 15,
                      "live_pressure_hpa": 1013.25, "live_rh_percent": 0},
        "force_law": "a_drag=-pi*rho/(8*BC_SI)*Cd(|v_air|/c)*|v_air|*v_air; a_Coriolis=-2*Omega cross v_ground; gravity=(0,-g,0)",
        "dry_atmosphere": "rho=100*P_hPa/(287.058*(T_C+273.15)); c=20.047*sqrt(T_C+273.15)",
        "versions": versions, "normal": NORMAL, "strict": STRICT,
        "brent": {"bracket_rad": [-0.05, 0.15], **ROOT_OPTIONS},
        "reference_convergence_limits": REFERENCE_LIMITS,
        "normal_strict_max_abs_difference": differences,
        "convergence_violations": violations,
        "future_app_limits_NOT_COMPARED": APP_LIMITS_NOT_COMPARED,
        "normal_cases": normal, "strict_cases": strict,
    }
    output = HERE / "b15_zero_atmosphere_fixture.json"
    output.write_text(json.dumps(fixture, indent=2, allow_nan=False) + "\n", encoding="utf-8", newline="\n")
    manifest = {"review": "PENDING independent high review; no trajectory implementation authorized by this artifact",
                "script_sha256": digest(Path(__file__)), "fixture_sha256": digest(output),
                "protected_before": before, "protected_after": after,
                "sources": SOURCES, "versions": versions,
                "command": "& ./.venv-math/Scripts/python.exe docs/audits/math/reference/b15_zero_atmosphere_reference.py",
                "stdout": stdout, "convergence": "FAIL: speed normal/strict difference exceeds fixed1e-6 m/s" if violations else "PASS: all predeclared reference limits met",
                "app_comparison": "NOT_RUN: reference-only; tolerances frozen before future comparison",
                "empirical_accuracy": "UNVERIFIED", "public_simple_diagnostic": "Separate fixed1.225/340.29 zero; no public policy alteration"}
    (HERE / "b15_zero_atmosphere_review_manifest.json").write_text(
        json.dumps(manifest, indent=2, allow_nan=False) + "\n", encoding="utf-8", newline="\n")

    if violations:
        raise RuntimeError("Predeclared reference convergence limits failed; artifacts preserved, do not widen")


if __name__ == "__main__":
    main()
