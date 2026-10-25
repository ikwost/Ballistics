"""S1 independent mathematical/point-mass references; no application execution.

Import/default/--verify write nothing. --generate exclusively creates two new
files in this packet after validating the prospectively frozen input register.
The immutable older reference's main/compute functions are never called.
"""
from __future__ import annotations

import argparse
from decimal import Decimal, localcontext
import hashlib
import importlib.util
import json
import math
from pathlib import Path
import platform

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()


def validate_inputs():
    register = json.loads((HERE / 'source-register.json').read_text(encoding='utf-8'))
    assert sha(HERE / 'protocol.json') == register['protocol']['sha256'], 'Protocol changed'
    for record in register['records']:
        assert sha(ROOT / record['path']) == record['sha256'], record['path']
        assert sha(HERE / record['snapshot']) == record['sha256'], record['snapshot']
    return json.loads((HERE / 'protocol.json').read_text(encoding='utf-8'))


def wilson(protocol):
    result = []
    for k in protocol['wilson']['k']:
        n = protocol['wilson']['n']
        with localcontext() as context:
            context.prec = 60
            nd, kd, z = Decimal(n), Decimal(k), Decimal('1.96')
            p = kd / nd
            denominator = 1 + z*z/nd
            center = (p + z*z/(2*nd))/denominator
            half = z*((p*(1-p)/nd + z*z/(4*nd*nd)).sqrt())/denominator
            low, high = max(Decimal(0), center-half), min(Decimal(1), center+half)
            decimal_bounds = [str(low), str(high)]
        # Independently invert n*(p_hat-p)^2 = z^2*p*(1-p).
        z2 = protocol['wilson']['z'] ** 2
        estimate = k/n
        a, b, c = n+z2, -(2*k+z2), k*k/n
        discriminant = b*b-4*a*c
        quadratic = [max(0.0, (-b-math.sqrt(discriminant))/(2*a)),
                     min(1.0, (-b+math.sqrt(discriminant))/(2*a))]
        residual = max(abs(float(d)-q) for d, q in zip(decimal_bounds, quadratic))
        assert residual <= protocol['wilson']['reference_absolute_probability_agreement']
        result.append({'k': k, 'n': n, 'z': 1.96, 'point_probability': estimate,
                       'decimal60_bounds': decimal_bounds, 'quadratic_bounds': quadratic,
                       'max_abs_agreement': residual})
    return result


def geometry(protocol, np, quad, binom):
    p = protocol['gaussian_geometry']
    conversion = np.float32(p['metres_per_moa_per_metre'])
    precision = np.float32(p['rifle_precision_moa'])
    divisor = np.float32(p['divisor'])
    ratio = np.float32(precision/divisor)
    product = np.float32(ratio*conversion)
    sigma = np.float32(product*np.float32(p['range_m']))
    representation = {name: {'value': float(value), 'hex': float(value).hex(),
                             'binary32_u32': int(value.view(np.uint32))}
                      for name, value in [('precision', precision), ('divisor', divisor),
                                          ('conversion', conversion), ('ratio', ratio),
                                          ('ratio_times_conversion', product), ('sigma_m', sigma)]}
    result = []
    for case in p['cases']:
        m = case['half_extent_sigma']
        square = case['type'] == 'IPSC_A_ZONE'
        def analytic(radius):
            return math.erf(radius/math.sqrt(2))**2 if square else -math.expm1(-radius*radius/2)
        def quadrature(radius):
            if square:
                one, err = quad(lambda x: math.exp(-x*x/2)/math.sqrt(2*math.pi),
                                -radius, radius, epsabs=1e-14, epsrel=1e-14)
                return one*one, 2*abs(one)*err+err*err
            return quad(lambda r: r*math.exp(-r*r/2), 0, radius,
                        epsabs=1e-14, epsrel=1e-14)
        ideal = analytic(m)
        check, quadrature_error = quadrature(m)
        assert abs(ideal-check) <= p['reference_absolute_agreement']
        assert abs(ideal-case['ideal_probability']) <= p['reference_absolute_agreement']
        # Inputs for future literal tests: rounded explicit dimensions, not preset factory sizes.
        dimension_cm = np.float32(2*m*float(sigma)*100)
        represented_radius = float(dimension_cm)/200/float(sigma)
        represented = analytic(represented_radius)
        check_repr, repr_error = quadrature(represented_radius)
        assert abs(represented-check_repr) <= p['reference_absolute_agreement']
        acceptance = p['future_application_acceptance']
        eps = acceptance['analytic_probability_uncertainty']
        tail = acceptance['tail_alpha']
        n = acceptance['n']
        lo = int(binom.ppf(tail, n, max(0.0, represented-eps)))
        hi = int(binom.ppf(1-tail, n, min(1.0, represented+eps)))
        # Check actual discrete tail probabilities, rather than a normal approximation.
        lower_tail = float(binom.cdf(lo-1, n, represented-eps))
        upper_tail = float(binom.sf(hi, n, represented+eps))
        assert lower_tail <= tail and upper_tail <= tail
        result.append({**case, 'ideal_probability_computed': ideal,
                       'quadrature_probability': check, 'quadrature_error_bound': quadrature_error,
                       'dimension_width_height_cm_f32': float(dimension_cm),
                       'dimension_cm_binary32_u32': int(dimension_cm.view(np.uint32)),
                       'represented_radius_sigma': represented_radius,
                       'represented_probability': represented, 'represented_quadrature': check_repr,
                       'represented_quadrature_error_bound': repr_error,
                       'represented_minus_ideal_probability': represented-ideal,
                       'future_S2_inclusive_hit_band': [lo, hi],
                       'exact_binomial_outside_tails_at_probability_envelope': [lower_tail, upper_tail]})
    return {'float32_conditioning': representation, 'cases': result,
            'acceptance_status': 'FROZEN_FOR_FUTURE_S2_NOT_EXECUTED',
            'zero_noise_control': p['future_application_acceptance']['zero_noise_control']}


def wind_moments(protocol, quad):
    p = protocol['gaussian_wind']
    u, sigma_u, sigma_angle = p['mean_speed_mps'], p['speed_sd_mps'], math.radians(p['angle_sd_degrees'])
    output = []
    for clock in p['clocks']:
        theta = clock*math.pi/6
        mean = u*math.sin(theta)*math.exp(-sigma_angle*sigma_angle/2)
        second = (u*u+sigma_u*sigma_u)*(1-math.cos(2*theta)*math.exp(-2*sigma_angle*sigma_angle))/2
        variance = second-mean*mean
        def weight(x):
            return math.exp(-x*x/2)/math.sqrt(2*math.pi)
        qmean, emean = quad(lambda x: u*math.sin(theta+sigma_angle*x)*weight(x),
                           -math.inf, math.inf, epsabs=1e-12, epsrel=1e-12)
        qsecond, esecond = quad(lambda x: (u*u+sigma_u*sigma_u)*math.sin(theta+sigma_angle*x)**2*weight(x),
                               -math.inf, math.inf, epsabs=1e-12, epsrel=1e-12)
        qvariance = qsecond-qmean*qmean
        agreement = max(abs(mean-qmean), abs(variance-qvariance))
        assert agreement <= p['reference_absolute_agreement']
        output.append({'clock': clock, 'theta_rad': theta, 'angle_sd_rad': sigma_angle,
                       'mean_crosswind_mps': mean, 'variance_mps2': variance,
                       'quadrature_mean_mps': qmean, 'quadrature_variance_mps2': qvariance,
                       'quadrature_mean_error_bound': emean, 'quadrature_second_moment_error_bound': esecond,
                       'max_abs_agreement': agreement})
    return output


def load_reference():
    path = ROOT / 'docs/audits/math/reference/sniper_point_mass_reference.py'
    spec = importlib.util.spec_from_file_location('immutable_independent_sniper_reference', path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)  # Verified main guard: table reads/checks only.
    return module


def point_mass(protocol, np, brentq):
    p = protocol['point_mass']
    ref = load_reference()
    assert ref.BC == p['bc'] and ref.MUZZLE == p['muzzle_mps'] and ref.SIGHT == p['sight_m']
    assert ref.G == p['constants']['gravity_mps2'] and len(ref.MACH) == 79
    zero = p['dry_zero']
    zero_rho, zero_sound = ref.atmosphere(zero['pressure_hpa'], zero['temperature_c'], zero['rh_percent'])
    live = p['live']
    rho, sound = ref.atmosphere(live['pressure_hpa'], live['temperature_c'], live['rh_percent'])
    modes = {}
    for mode in ('normal', 'strict'):
        settings = p[mode]
        args = (settings['rtol'], settings['atol'], settings['max_step_s'])
        trials = []
        def residual(angle):
            state, time = ref.solve_to_range(zero['distance_m'], angle, zero_rho, zero_sound,
                                            tuple(zero['wind_xyz_mps']), tuple(zero['omega_xyz_rad_s']), *args)
            value = float(state[1])
            trials.append({'angle_rad': angle, 'residual_m': value, 'event_time_s': time})
            return value
        angle = brentq(residual, *zero['root_bracket_rad'], xtol=zero['brent_xtol_rad'], rtol=zero['brent_rtol'])
        zero_residual = residual(angle)
        assert abs(zero_residual) <= p['convergence_absolute']['zero_residual_m']
        rows = []
        for distance in p['main_grid']['range_m']:
            configurations = [(0.0, None)] + [(speed, clock) for speed in p['main_grid']['wind_speed_mps'] for clock in p['main_grid']['clock']]
            for speed, clock in configurations:
                # Exact cardinal direction vectors avoid irrelevant sin(pi) rounding artifacts.
                directions = {0: (-1.0,0.0,0.0), 3: (0.0,0.0,-1.0), 9: (0.0,0.0,1.0)}
                wind = tuple(speed*v for v in directions[clock]) if clock is not None else (0.0,0.0,0.0)
                state, time = ref.solve_to_range(distance, angle, rho, sound, wind, tuple(live['omega_xyz_rad_s']), *args)
                assert np.all(np.isfinite(state)) and math.isfinite(time) and abs(float(state[0])-distance) < 1e-9
                ground_speed = float(np.linalg.norm(state[3:6]))
                air_speed = float(np.linalg.norm(state[3:6]-np.asarray(wind)))
                rows.append({'name': f'r{distance}_u{speed:g}_clock{clock}' if clock is not None else f'r{distance}_calm_control',
                             'range_m': distance, 'wind_speed_mps': speed, 'clock': clock, 'wind_xyz_mps': wind,
                             'state_xyz_vxyz_SI': state.tolist(), 'drop_m': float(state[1]), 'lateral_m': float(state[2]),
                             'speed_mps': ground_speed, 'air_relative_speed_mps': air_speed, 'time_s': time,
                             'mach': air_speed/sound, 'energy_j': 0.5*ref.MASS_KG*ground_speed**2})
        for row in rows:
            calm = next(x for x in rows if x['clock'] is None and x['range_m'] == row['range_m'])
            row['incremental_lateral_minus_rotating_calm_m'] = row['lateral_m']-calm['lateral_m']
        modes[mode] = {'bore_rad': angle, 'zero_residual_m': zero_residual, 'zero_root_trials': trials, 'cases': rows}
    maxima = {key: max(abs(a[key]-b[key]) for a,b in zip(modes['normal']['cases'], modes['strict']['cases'], strict=True))
              for key in p['convergence_absolute'] if key != 'zero_residual_m'}
    convergence = {key: {'max_abs_difference': delta,
                         'predeclared_absolute_limit': p['convergence_absolute'][key],
                         'status': 'PASS' if delta <= p['convergence_absolute'][key] else 'FAIL'}
                   for key, delta in maxima.items()}
    return {'zero_density_kg_m3': zero_rho, 'zero_sound_mps': zero_sound,
            'legacy_zero_context_NOT_used': {'density_kg_m3': 1.225, 'sound_mps': 340.29},
            'live_density_kg_m3': rho, 'live_sound_mps': sound,
            'bc_si_kg_m2': ref.BC*ref.BC_SI_PER_LB_IN2, 'mass_kg': ref.MASS_KG,
            **modes, 'max_normal_strict_abs_difference': maxima, 'convergence': convergence}


def compute():
    protocol = validate_inputs()
    import numpy as np
    import scipy
    from scipy.integrate import quad
    from scipy.optimize import brentq
    from scipy.stats import binom
    environment = {'python': platform.python_version(), 'numpy': np.__version__, 'scipy': scipy.__version__}
    for key, value in environment.items():
        assert value == protocol['environment_required'][key], (key,value)
    fixtures = {'schema': 'ballisticspec.s1.independent-fixtures.v1', 'protocol_sha256': sha(HERE/'protocol.json'),
                'source_register_sha256': sha(HERE/'source-register.json'), 'environment': environment,
                'wilson': wilson(protocol), 'gaussian_geometry': geometry(protocol,np,quad,binom),
                'gaussian_wind': wind_moments(protocol,quad), 'point_mass': point_mass(protocol,np,brentq)}
    comparison = {'schema': 'ballisticspec.s1.reference-comparison.v1', 'protocol_sha256': sha(HERE/'protocol.json'),
                  'application_comparison': 'NOT_RUN_S1', 'native_tests': 'NOT_RUN_S1',
                  'wilson_max_abs_agreement': max(x['max_abs_agreement'] for x in fixtures['wilson']),
                  'gaussian_geometry_max_abs_agreement': max(abs(x['ideal_probability_computed']-x['quadrature_probability']) for x in fixtures['gaussian_geometry']['cases']),
                  'gaussian_wind_max_abs_agreement': max(x['max_abs_agreement'] for x in fixtures['gaussian_wind']),
                  'point_mass_normal_strict_max_abs_difference': fixtures['point_mass']['max_normal_strict_abs_difference'],
                  'main_cases': 18, 'calm_controls': 3, 'modes': 2,
                  'independent_reference_convergence': 'PASS' if all(x['status'] == 'PASS' for x in fixtures['point_mass']['convergence'].values()) else 'FAIL',
                  'scope': 'Conditional math/numerical model convergence only. S2, empirical accuracy and universal wind/WEZ correctness remain unverified.'}
    return fixtures, comparison


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument('--generate', action='store_true')
    mode.add_argument('--verify', action='store_true')
    args = parser.parse_args()
    if not (args.generate or args.verify):
        parser.print_help()
        return
    if args.generate:
        assert not (HERE/'fixtures.json').exists() and not (HERE/'comparison.json').exists(), 'Refuse overwrite'
    fixtures, comparison = compute()
    for filename, value in [('fixtures.json',fixtures), ('comparison.json',comparison)]:
        if args.generate:
            with (HERE/filename).open('x',encoding='utf-8',newline='\n') as f:
                json.dump(value,f,indent=2,allow_nan=False)
                f.write('\n')
        else:
            expected = json.loads((HERE/filename).read_text(encoding='utf-8'))
            # JSON round-trip normalizes tuple/list representations without changing numbers.
            assert expected == json.loads(json.dumps(value,allow_nan=False)), filename+' is not reproducible'
    print(json.dumps({'mode': 'verify' if args.verify else 'generate', **comparison},allow_nan=False))
    if comparison['independent_reference_convergence'] != 'PASS':
        raise SystemExit(1)


if __name__ == '__main__':
    main()
