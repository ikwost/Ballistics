"""Stdlib-only failure-safe aggregation; no model integration or file writes."""

def expected_case_names(p):
    names=[]
    for distance in p['main_grid']['range_m']:
        names.append(f'r{distance}_calm_control')
        for speed in p['main_grid']['wind_speed_mps']:
            for clock in p['main_grid']['clock']:
                names.append(f'r{distance}_u{speed:g}_clock{clock}')
    return names

def aggregate_modes(modes,p):
    """Retain raw inputs unchanged; reject inventories without truncating rows.

    Successful 21+21 fixtures preserve the original row/maxima arithmetic and
    ordering exactly. Failure diagnostics supplement, rather than replace,
    the complete caller-owned raw case/zero-trial/error structures.
    """
    names=expected_case_names(p)
    expected=set(names)
    indexed={}
    inventory_diagnostics={}
    all_pass=True
    for name in ('normal','strict'):
        mode=modes[name]
        cases=mode['cases']
        index={}
        duplicates=[]
        unexpected=[]
        for case in cases:
            case_name=case.get('name')
            if case_name not in expected:
                unexpected.append(case_name)
            if case_name in index:
                duplicates.append(case_name)
            else:
                # First occurrence supplies a diagnostic residual only. A duplicate
                # always rejects the group; complete duplicates stay in raw cases.
                index[case_name]=case
        missing=[case_name for case_name in names if case_name not in index]
        if missing or duplicates or unexpected or len(cases)!=len(names):
            all_pass=False
            inventory_diagnostics[name]={'missing':missing,'duplicates':duplicates,'unexpected':unexpected,
                'raw_case_count':len(cases),'expected_case_count':len(names)}
        if mode['zero_status']!='PASS':all_pass=False
        indexed[name]=index
    channels={k:v for k,v in p['convergence_absolute'].items() if k!='zero_residual_m'}
    residuals=[]
    maxima={k:0.0 for k in channels}
    for name in names:
        normal=indexed['normal'].get(name)
        strict=indexed['strict'].get(name)
        if normal is None or strict is None:
            all_pass=False
            residuals.append({'name':name,'status':'FAIL_MISSING_CASE',
                'normal_present':normal is not None,'strict_present':strict is not None,
                'normal_status':normal.get('status') if normal is not None else None,
                'strict_status':strict.get('status') if strict is not None else None})
            continue
        if normal['status']!='RANGE_REACHED' or strict['status']!='RANGE_REACHED':
            all_pass=False
            residuals.append({'name':normal['name'],'status':'FAIL_UNSUPPORTED_OR_UNREACHED',
                'normal_status':normal['status'],'strict_status':strict['status']})
            continue
        fields={}
        for channel,bound in channels.items():
            signed=normal[channel]-strict[channel]
            absolute=abs(signed)
            maxima[channel]=max(maxima[channel],absolute)
            fields[channel]={'signed_normal_minus_strict':signed,'absolute_difference':absolute,
                'absolute_limit':bound,'status':'PASS' if absolute<=bound else 'FAIL'}
            if absolute>bound:all_pass=False
        residuals.append({'name':normal['name'],'channels':fields})
    return residuals,maxima,all_pass,inventory_diagnostics
