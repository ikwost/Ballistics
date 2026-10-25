"""Explicit approved two-file candidate edit; import/default writes nothing."""
import argparse
from pathlib import Path

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]

def main():
    p=argparse.ArgumentParser();p.add_argument('--apply',action='store_true');a=p.parse_args()
    if not a.apply:p.print_help();return
    source=ROOT/'feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt'
    raw=source.read_bytes();assert raw==(HERE/'historical-BuzzerPlayer.kt.snapshot').read_bytes()
    n=b'\r\n' if b'\r\n' in raw else b'\n'
    raw=raw.replace(b'import kotlinx.coroutines.CoroutineDispatcher',b'import kotlinx.coroutines.CancellationException'+n+b'import kotlinx.coroutines.CoroutineDispatcher')
    helper=n.join([b'    private fun checkedSampleCount(durationMs: Int): Int {',
        b'        require(durationMs > 0) { "Buzzer duration must be positive" }',
        b'        val samples = durationMs.toLong() * sampleRate.toLong() / 1000L',
        b'        require(samples > 0L && samples <= Int.MAX_VALUE.toLong()) { "Buzzer sample count is unrepresentable" }',
        b'        val bytes = samples * 2L',
        b'        require(bytes > 0L && bytes <= Int.MAX_VALUE.toLong()) { "Buzzer PCM byte count is unrepresentable" }',
        b'        return samples.toInt()',b'    }',b'',b''])
    raw=raw.replace(b'    private fun generateDualTone(',helper+b'    private fun generateDualTone(')
    assert raw.count(b'val numSamples = (durationMs * sampleRate) / 1000')==2
    raw=raw.replace(b'val numSamples = (durationMs * sampleRate) / 1000',b'val numSamples = checkedSampleCount(durationMs)')
    for old,count in [(n.join([b'        } catch (_: Exception) {',b'            triggerHapticBurst']),2),
                      (n.join([b'            } catch (_: Exception) {',b'            } finally {']),1),
                      (n.join([b'        } catch (_: Exception) {',b'        } finally {']),1)]:
        assert raw.count(old)==count,(old,raw.count(old))
        spaces=12 if old.startswith(b'            }') else 8
        indent=b' '*spaces
        raw=raw.replace(old,indent+b'} catch (cancelled: CancellationException) {'+n+indent+b'    throw cancelled'+n+old)
    source.write_bytes(raw)
    test=ROOT/'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayerDurationBoundaryTest.kt'
    raw=test.read_bytes();assert raw==(HERE/'historical-BuzzerPlayerDurationBoundaryTest.kt.snapshot').read_bytes()
    for marker,added in [
        (b'        boundary.capture("preset-start200")',b'        assertEquals("cf31249bf939fbf658562cf81c52389395c0106f4d8c06bff2765b83933d03f4", BuzzerBoundaryFixture.pcmHash(boundary.buffers.single()))'),
        (b'        boundary.capture("preset-par150")',b'        assertEquals("b9f9f55168da39c7f48715e0449588572fcb77bfbc21a163b6305dc43950be6e", BuzzerBoundaryFixture.pcmHash(boundary.buffers.single()))'),
        (b'        boundary.capture("preset-completion80")',b'        assertEquals("0f04d252c1848464e93641a11fd28bac6853a109c1e9c672fb70ae926fd18c25", BuzzerBoundaryFixture.pcmHash(boundary.buffers[0]))\n        assertEquals("0f04d252c1848464e93641a11fd28bac6853a109c1e9c672fb70ae926fd18c25", BuzzerBoundaryFixture.pcmHash(boundary.buffers[1]))')]:
        assert raw.count(marker)==1
        raw=raw.replace(marker,marker+b'\n'+added)
    test.write_bytes(raw)
    print('Approved source spans and four additive literal PCM assertions applied')

if __name__=='__main__':main()
