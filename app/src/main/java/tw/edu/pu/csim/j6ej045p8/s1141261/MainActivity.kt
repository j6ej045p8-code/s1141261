package tw.edu.pu.csim.j6ej045p8.s1141261

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.recognition.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.recognition.Ink
import tw.edu.pu.csim.j6ej045p8.s1141261.ui.theme.S1141261Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 固定為橫式畫面
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        enableEdgeToEdge()
        setContent {
            S1141261Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ExamScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

data class Animal(
    val name: String,
    val label: String,   // 英文名稱，用來和辨識結果比對
    @DrawableRes val imageRes: Int
)

// 整個畫面：左邊動物清單，右邊塗鴉區
@Composable
fun ExamScreen(modifier: Modifier = Modifier) {
    // 目前點選的動物，還沒點選時是 null
    var selectedAnimal by remember { mutableStateOf<Animal?>(null) }

    Row(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(150.dp)
                .fillMaxHeight()
        ) {
            Text("動物塗鴉 (吳冠臻)")
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                selectedAnimal?.let { "請畫出 ${it.name} (${it.label})" }
                    ?: "上下捲動，點選動物"
            )
            Spacer(modifier = Modifier.height(20.dp))
            AnimalList(
                modifier = Modifier.weight(1f),
                onAnimalClick = { animal -> selectedAnimal = animal }
            )
        }

        DrawingArea(
            animal = selectedAnimal,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 10.dp, end = 20.dp, bottom = 20.dp)
        )
    }
}

// 左側：可上下捲動的動物圖片，點選後把動物傳回 ExamScreen
@Composable
fun AnimalList(
    modifier: Modifier = Modifier,
    onAnimalClick: (Animal) -> Unit
) {
    val animals = listOf(
        Animal("幸福魚", "fish", R.drawable.fish),
        Animal("喜樂羊", "sheep", R.drawable.sheep),
        Animal("平安鴿", "dove", R.drawable.dove),
    )

    LazyColumn(modifier = modifier.fillMaxWidth()) {
        items(animals) { animal ->
            Image(
                painter = painterResource(id = animal.imageRes),
                contentDescription = animal.name,
                modifier = Modifier
                    .size(150.dp)
                    .clickable { onAnimalClick(animal) }
            )
        }
    }
}

// 辨識模型：zxx-Zsym-x-autodraw
val autodrawModel: DigitalInkRecognitionModel by lazy {
    val identifier =
        DigitalInkRecognitionModelIdentifier.fromLanguageTag("zxx-Zsym-x-autodraw")!!
    DigitalInkRecognitionModel.builder(identifier).build()
}

// 下載模型；已經下載過就會直接成功
fun downloadModel() = RemoteModelManager.getInstance()
    .download(autodrawModel, DownloadConditions.Builder().build())

// 把筆劃交給模型辨識，成功時回傳英文名稱，失敗時回傳 null
fun recognizeDrawing(strokes: List<List<Offset>>, onResult: (String?) -> Unit) {
    // 把座標轉成 ML Kit 使用的 Ink
    val inkBuilder = Ink.builder()
    strokes.forEach { points ->
        val strokeBuilder = Ink.Stroke.builder()
        points.forEach { strokeBuilder.addPoint(Ink.Point.create(it.x, it.y)) }
        inkBuilder.addStroke(strokeBuilder.build())
    }
    val ink = inkBuilder.build()

    downloadModel()
        .addOnSuccessListener {
            val recognizer = DigitalInkRecognition.getClient(
                DigitalInkRecognizerOptions.builder(autodrawModel).build()
            )
            recognizer.recognize(ink)
                // 第一個候選答案就是最可能的結果
                .addOnSuccessListener { result -> onResult(result.candidates.firstOrNull()?.text) }
                .addOnFailureListener { onResult(null) }
                .addOnCompleteListener { recognizer.close() }
        }
        .addOnFailureListener { onResult(null) }
}

// 右側：辨識、清除按鈕與畫布
@Composable
fun DrawingArea(animal: Animal?, modifier: Modifier = Modifier) {
    // 每一筆劃是一串座標點，全部筆劃存在 strokes
    val strokes = remember { mutableStateListOf<SnapshotStateList<Offset>>() }

    // 右上方的提示文字
    var tip by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }

    // App 開啟時先下載模型，第一次辨識就不用等太久
    LaunchedEffect(Unit) { downloadModel() }

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    if (strokes.isEmpty()) {
                        tip = "請先塗鴉"
                    } else {
                        tip = "辨識中..."
                        recognizeDrawing(strokes) { answer ->
                            // 等待期間如果已按清除，就不顯示結果
                            if (strokes.isNotEmpty()) {
                                tip = when {
                                    answer == null -> "辨識失敗，請確認網路後再試"
                                    animal == null -> "辨識結果: $answer，請先點選動物"
                                    answer.equals(animal.label, ignoreCase = true) ->
                                        "辨識結果: $answer，答對了！"
                                    else -> "辨識結果: $answer，與題目不符！"
                                }
                            }
                        }
                    }
                }
            ) {
                Text("辨識")
            }

            Spacer(modifier = Modifier.width(20.dp))

            Button(
                onClick = {
                    strokes.clear()
                    tip = "請在畫布塗鴉，再按「辨識」"
                }
            ) {
                Text("清除")
            }

            Spacer(modifier = Modifier.width(20.dp))

            Text(tip)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(width = 2.dp, color = Color.Blue)
                .clipToBounds()   // 避免畫到框外
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { start ->
                            // 手指按下：開始新的一筆
                            strokes.add(mutableStateListOf(start))
                            tip = ""
                        },
                        onDrag = { change, _ ->
                            // 手指移動：把座標加到目前這一筆
                            change.consume()
                            strokes.lastOrNull()?.add(change.position)
                        }
                    )
                }
        ) {
            strokes.forEach { points ->
                val path = Path()
                points.forEachIndexed { index, point ->
                    if (index == 0) {
                        path.moveTo(point.x, point.y)
                    } else {
                        path.lineTo(point.x, point.y)
                    }
                }
                drawPath(
                    path = path,
                    color = Color.Black,
                    style = Stroke(
                        width = 6.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}