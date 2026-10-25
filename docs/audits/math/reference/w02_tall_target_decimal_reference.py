from decimal import Decimal, localcontext
import json, sys
# NIST DLMF4.19 E1/E2; independent Taylor series, no Kotlin/app outputs.
with localcontext() as ctx:
    ctx.prec = 90
    x = Decimal(".01")
    sin_term = x
    cos_term = Decimal(1)
    sine = sin_term
    cosine = cos_term
    for n in range(1, 50):
        sin_term *= -(x*x) / Decimal((2*n)*(2*n+1))
        cos_term *= -(x*x) / Decimal((2*n-1)*(2*n))
        sine += sin_term
        cosine += cos_term
    expected = Decimal(100)*sine/cosine
    print(json.dumps({"python":sys.version,"precision":90,"terms":50,"decimal_radians":str(x),"expected_shift_m":str(expected),"ssf_observed1":str(expected),"tcv_observed1":str(Decimal(1)/expected),"ssf_observed2":str(expected/2),"tcv_observed2":str(2/expected)},indent=2))
