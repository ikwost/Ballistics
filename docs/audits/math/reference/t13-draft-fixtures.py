from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(path,data):
    with path.open('xb') as f:f.write(data)
policy=json.loads((ref/'t13-predeclared-planning.json').read_bytes())
common='''import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
'''
fixture='''    private fun encodedSource(context: Context, orientation: Int): File {
        val file = File.createTempFile("t13_exif_", ".jpg", context.cacheDir)
        val pixels = IntArray(400 * 300) { index ->
            val x = index % 400
            val y = index / 400
            when {
                y < 150 && x < 200 -> Color.RED
                y < 150 -> Color.GREEN
                x < 200 -> Color.YELLOW
                else -> Color.BLUE
            }
        }
        val bitmap = Bitmap.createBitmap(pixels, 400, 300, Bitmap.Config.ARGB_8888)
        try {
            FileOutputStream(file).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        assertEquals(orientation, ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
        return file
    }

    private fun assertPixels(bitmap: Bitmap, width: Int, height: Int, colors: IntArray) {
        println("T13 actualSdk=${android.os.Build.VERSION.SDK_INT} actualDimensions=${bitmap.width}x${bitmap.height} expected=${width}x${height}")
        assertEquals(width, bitmap.width)
        assertEquals(height, bitmap.height)
        val points = arrayOf(width / 4 to height / 4, 3 * width / 4 to height / 4,
            width / 4 to 3 * height / 4, 3 * width / 4 to 3 * height / 4)
        points.forEachIndexed { index, (x, y) ->
            val actual = bitmap.getPixel(x, y)
            val expected = colors[index]
            println("T13 quadrant=$index rgb=${Color.red(actual)},${Color.green(actual)},${Color.blue(actual)}")
            assertTrue("quadrant $index red", kotlin.math.abs(Color.red(actual) - Color.red(expected)) <= 40)
            assertTrue("quadrant $index green", kotlin.math.abs(Color.green(actual) - Color.green(expected)) <= 40)
            assertTrue("quadrant $index blue", kotlin.math.abs(Color.blue(actual) - Color.blue(expected)) <= 40)
        }
    }
'''
paths=[]
for kind,package,name,sdk in [('decoder','com.eli.ballisticspec.ui.target.components.canvas','TargetCanvasExifOrientationTest',27),('warp','com.eli.ballisticspec.data.scanner','PerspectiveWarpExifOrientationTest',34)]:
    extra='import androidx.compose.ui.graphics.asAndroidBitmap\n' if kind=='decoder' else 'import android.graphics.BitmapFactory\nimport com.eli.ballisticspec.core.model.PointF\nimport com.eli.ballisticspec.domain.scanner.PerspectiveQuad\nimport kotlinx.coroutines.runBlocking\n'
    content=f'package {package}\n\n'+common+extra+f'\n@RunWith(RobolectricTestRunner::class)\n@GraphicsMode(GraphicsMode.Mode.NATIVE)\n@Config(sdk = [{sdk}])\nclass {name} {{\n'
    for c in policy['cases']:
        label=f"exif{c['orientation']}manual{c['manual_cw_degrees']}"
        colors=', '.join('Color.'+{'R':'RED','G':'GREEN','Y':'YELLOW','B':'BLUE'}[v] for v in c['quadrant_order'])
        content+=f'    @Test\n    fun {label}()'+(' = runBlocking' if kind=='warp' else '')+' {\n'
        content+=f"        assertOrientation({c['orientation']}, {c['manual_cw_degrees']}f, {c['width']}, {c['height']}, intArrayOf({colors}))\n    }}\n\n"
    if kind=='decoder':
        content+='''    private fun assertOrientation(orientation: Int, manual: Float, width: Int, height: Int, colors: IntArray) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = encodedSource(context, orientation)
        try {
            val image = requireNotNull(decodeTargetImageSafely(context, source.toURI().toString(), manual))
            val bitmap = image.asAndroidBitmap()
            try { assertPixels(bitmap, width, height, colors) } finally { bitmap.recycle() }
        } finally { source.delete() }
    }

'''
    else:
        content+='''    private suspend fun assertOrientation(orientation: Int, manual: Float, width: Int, height: Int, colors: IntArray) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = encodedSource(context, orientation)
        var output: File? = null
        try {
            val uri = PerspectiveWarpUtil.applyDocumentScan(context, source.toURI().toString(),
                PerspectiveQuad(PointF(0f, 0f), PointF(width.toFloat(), 0f),
                    PointF(width.toFloat(), height.toFloat()), PointF(0f, height.toFloat())),
                width.toFloat(), height.toFloat(), manual, false)
            output = File(requireNotNull(uri.path))
            val bitmap = requireNotNull(BitmapFactory.decodeFile(output.absolutePath))
            try { assertPixels(bitmap, width, height, colors) } finally { bitmap.recycle() }
        } finally { output?.delete(); source.delete() }
    }

'''
    content+=fixture+'}\n'
    base='feature/target/impl/src/test/java/' if kind=='decoder' else 'core/data/src/test/java/'
    relative=base+package.replace('.','/')+'/'+name+'.kt'
    data=content.encode('utf-8');create(root/relative,data)
    create(ref/f't13-{kind}-pretest.kt.snapshot',data)
    paths.append(dict(path=relative,sha256=sha(data),sdk=sdk,methods=10))
probe='core/data/src/test/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpPerformanceProbeTest.kt'
assert sha((root/probe).read_bytes())=='DA673801EA8B1284F1E62D03B3DB2F1BF39F03C35812C8F91BAE16571A36D1D5'
supplement=dict(status='T13 fixtures frozen BEFORE any outputs; planning corrections authoritative',decoder='ActualSDK27 legacy public decoder attempt; runtime not cached, availability not claimed. Stop unavailable route before source-equivalent seam consideration.',warp='Actual public warp ALWAYS BitmapFactory/allSDK; supportedSDK34 NATIVE independently tests reflection omission, not a legacy-only crop claim.',methods=20,expectations='Literal dimensions/quadrants/channel40 from immutable planning; actualencodedJPEG100+Exifsave/readback; cleanup only fixture-owned cachefiles. No alternate-transform helper oracle.',probe=dict(path=probe,sha256=sha((root/probe).read_bytes()),protocol='Unchanged3warm/9raw time samples/normal2048 source+2047 quad. SDK34desktopobservational normalpathcost, no causalreflection/hardware/nativeallocation claim'),tests=paths)
create(ref/'t13-pretest-policy.json',(json.dumps(supplement,indent=2)+'\n').encode('utf-8'))
planning=json.loads((ref/'t13-planning-review-packet.json').read_bytes())
for p in planning['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
names=['t13-decoder-pretest.kt.snapshot','t13-warp-pretest.kt.snapshot','t13-pretest-policy.json','t13-draft-fixtures.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.extend(dict(path=p['path'],sha256=p['sha256']) for p in paths)
pins.append(dict(path=probe,sha256=sha((root/probe).read_bytes())))
create(ref/'t13-pretest-review-packet.json',(json.dumps(dict(status='HIGH pre-output fixture review pending; no execution',planning_pins_verified=15,pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t13-pretest-review-packet.json').read_bytes()),len(pins))
