from pathlib import Path
import hashlib,json,difflib
r=Path('docs/audits/math/reference')
def new(n,s):
    with (r/n).open('xb') as f:f.write(s.encode('utf-8'))
p=Path('feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/WindClockBoundaryTest.kt')
old=p.read_text(encoding='utf-8')
a='''    @Test fun ordinaryRightCrosswindRetainsPositiveAj() = runTest(dispatcher) {
        advanceUntilIdle(); vm.onAction(SniperUiAction.UpdateWindSpeed(10f, 15f))
        vm.onAction(SniperUiAction.UpdateWindDirection(3f))
        assertEquals(.1f, vm.uiState.value.aerodynamicJumpMil, 2e-8f)'''
b='''    @Test fun ordinaryRightCrosswindRetainsPositiveAj() = runTest(dispatcher) {
        val primary: SniperFiringSolution = mockk(relaxed = true) {
            every { aerodynamicJumpMil } returns .1f
        }
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) } returns primary
        advanceUntilIdle(); vm.onAction(SniperUiAction.UpdateWindSpeed(10f, 15f))
        vm.onAction(SniperUiAction.UpdateWindDirection(3f))
        advanceUntilIdle()
        assertEquals(.1f, vm.uiState.value.aerodynamicJumpMil, 2e-8f)'''
assert old.count(a)==1
proposal=old.replace(a,b);assert proposal.replace(b,a)==old
new('w17-w13-fixture.proposal',proposal)
new('w17-w13-fixture-transforms.json',json.dumps({'old':a,'new':b,'inverse_matches_baseline':True},indent=2)+'\n')
new('w17-w13-fixture.diff',''.join(difflib.unified_diff(old.splitlines(True),proposal.splitlines(True))))
runner=(r/'w13-run-named-stage.ps1').read_text(encoding='utf-8')
runner=runner.replace("$testModule=if($Class -eq 'WindRoseDialTest'){'app'}else{'feature/sniper/impl'}","$testModule='feature/sniper/impl'")
new('w17-run-named-stage.ps1',runner)
template=(r/'w13-vm-green.init.gradle').read_text(encoding='utf-8')
for stage in ['w17-publication-red','w17-publication-green','w17-vm-compat','w17-async-compat','w17-clock-compat']:
    new(stage+'.init.gradle',template.replace('w13-vm-green',stage))
new('w17-pretest-ref.json',json.dumps({'units':'Float MIL = mrad','fake_primary_values':[.025,-.0375], 'tolerance':'Float raw bits exact publication; unchanged existing compatibility tolerances','cases':8,'actual_profile':{'twist_inches':8,'bullet_length_inches':1.25,'wind_mps':5,'clock_hour':3},'accuracy':'Publication agreement only; empirical AJ accuracy OPEN; profile handedness not forwarded and RH raw default preserved'},indent=2)+'\n')
