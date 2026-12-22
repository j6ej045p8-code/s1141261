package tw.edu.pu.csim.j6ej045p8.s1141261

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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
    @DrawableRes val imageRes: Int
)

// 整個畫面：左邊動物清單，右邊塗鴉區
@Composable
fun ExamScreen(modifier: Modifier = Modifier) {

    var hint by remember {
        mutableStateOf("上下捲動，點選動物")
    }
        Row(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(150.dp)
                    .fillMaxHeight()
            ) {
                Text("動物塗鴉 (吳冠臻)")
                Spacer(modifier = Modifier.height(20.dp))
                Text(hint)
                Spacer(modifier = Modifier.height(20.dp))
                AnimalList(
                    modifier = Modifier.weight(1f),
                    onAnimalClick = { animal -> hint = "請畫出 ${animal.name}" }
                )
            }

            DrawingArea(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 10.dp, end = 20.dp, bottom = 20.dp)
            )
        }
    }


    // 左側：可上下捲動的動物圖片，點選後顯示名稱
    @Composable
    fun AnimalList(
        modifier: Modifier = Modifier,
        onAnimalClick: (Animal) -> Unit
    ) {


        val animals = listOf(
            Animal("幸福魚(fish)", R.drawable.fish),
            Animal("喜樂羊(sheep)", R.drawable.sheep),
            Animal("平安鴿(dove)", R.drawable.dove),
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

    // 右側：辨識、清除按鈕與畫布
    @Composable
    fun DrawingArea(modifier: Modifier = Modifier) {
        val context = LocalContext.current

        // 每一筆劃是一串座標點，全部筆劃存在 strokes
        val strokes = remember { mutableStateListOf<SnapshotStateList<Offset>>() }

        // 右上方的提示文字
        var tip by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }

        Column(modifier = modifier) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val message = if (strokes.isEmpty()) {
                            "請先在畫布塗鴉"
                        } else {
                            // TODO: 在這裡用 strokes 進行辨識，並顯示結果
                            "辨識功能尚未完成"
                        }
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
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
