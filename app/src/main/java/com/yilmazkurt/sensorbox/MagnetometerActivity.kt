package com.yilmazkurt.sensorbox

import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.yilmazkurt.sensorbox.R
import java.math.RoundingMode
import kotlin.math.abs

class MagnetometerActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var magnetometer: Sensor? = null

    private lateinit var chartX: LineChart
    private lateinit var chartY: LineChart
    private lateinit var chartZ: LineChart

    private lateinit var entriesX: ArrayList<Entry>
    private lateinit var lineDataSetX: LineDataSet
    private lateinit var lineDataX: LineData

    private lateinit var entriesY: ArrayList<Entry>
    private lateinit var lineDataSetY: LineDataSet
    private lateinit var lineDataY: LineData

    private lateinit var entriesZ: ArrayList<Entry>
    private lateinit var lineDataSetZ: LineDataSet
    private lateinit var lineDataZ: LineData

    private var startTime: Long? = null
    private var pauseStartTime: Long? = null
    private var totalPausedDuration: Long = 0L

    private var currentMaxX = 5f
    // currentMaxY değeri 100f'den 50f'ye düşürüldü
    private var currentMaxY = 50f

    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_magnetometer)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.magnetometer)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val toolbar: Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener {
            sensorManager.unregisterListener(this)
            finish()
        }

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        setupChartX()
        setupChartY()
        setupChartZ()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_start -> {
                if (startTime == null) {
                    startTime = System.currentTimeMillis()
                } else if (pauseStartTime != null) {
                    totalPausedDuration += System.currentTimeMillis() - pauseStartTime!!
                    pauseStartTime = null
                }

                isRunning = true

                magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
                magnetometer?.let {
                    // Sensör gecikmesini daha akıcı olması için SensorManager.SENSOR_DELAY_UI olarak bırakıyorum
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                    Toast.makeText(this, "Magnetometer started", Toast.LENGTH_SHORT).show()
                } ?: run {
                    Toast.makeText(this, "Magnetometer not found", Toast.LENGTH_SHORT).show()
                }
                true
            }
            R.id.action_stop -> {
                isRunning = false
                pauseStartTime = System.currentTimeMillis()
                sensorManager.unregisterListener(this)
                Toast.makeText(this, "Magnetometer stopped", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_reset -> {
                resetAll()
                isRunning = false
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_MAGNETIC_FIELD || !isRunning) return

        val currentTimeMillis = System.currentTimeMillis()

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        findViewById<TextView>(R.id.textViewXYZ).text =
            "X: %.2f\nY: %.2f\nZ: %.2f".format(x, y, z)

        val elapsedTime = (currentTimeMillis - startTime!! - totalPausedDuration).toFloat() / 1000f

        if (elapsedTime > currentMaxX) {
            currentMaxX *= 2
            chartX.xAxis.axisMaximum = currentMaxX
            chartY.xAxis.axisMaximum = currentMaxX
            chartZ.xAxis.axisMaximum = currentMaxX
        }

        // Y ekseni değerlerinin otomatik ölçeklenmesi için
        val maxValue = maxOf(abs(x), abs(y), abs(z))
        if (maxValue > currentMaxY) {
            // Mevcut max Y değerini, en büyük sensör değerini kapsayacak şekilde artır
            while (maxValue > currentMaxY) {
                currentMaxY *= 1.5f // Daha küçük adımlarla büyütebiliriz, örneğin 1.5f
            }
            // Yuvarlama yaparak daha düzgün sınırlar sağlayabiliriz
            currentMaxY = (currentMaxY / 10f).toBigDecimal().setScale(0, RoundingMode.CEILING).toFloat() * 10f

            chartX.axisLeft.axisMaximum = currentMaxY
            chartY.axisLeft.axisMaximum = currentMaxY
            chartZ.axisLeft.axisMaximum = currentMaxY
            chartX.axisLeft.axisMinimum = -currentMaxY
            chartY.axisLeft.axisMinimum = -currentMaxY
            chartZ.axisLeft.axisMinimum = -currentMaxY
        } else if (maxValue < (currentMaxY / 3f) && currentMaxY > 50f) { // Y ekseni çok büyüdüyse küçültme mantığı (isteğe bağlı)
            // Eğer en büyük değer mevcut aralığın üçte birinden az ise ve aralık çok büyükse küçült
            while (maxValue < (currentMaxY / 3f) && currentMaxY > 50f) {
                currentMaxY /= 1.5f // Küçük adımlarla küçült
            }
            currentMaxY = (currentMaxY / 10f).toBigDecimal().setScale(0, RoundingMode.FLOOR).toFloat() * 10f
            if (currentMaxY < 50f) currentMaxY = 50f // Minimum değeri 50'de tut

            chartX.axisLeft.axisMaximum = currentMaxY
            chartY.axisLeft.axisMaximum = currentMaxY
            chartZ.axisLeft.axisMaximum = currentMaxY
            chartX.axisLeft.axisMinimum = -currentMaxY
            chartY.axisLeft.axisMinimum = -currentMaxY
            chartZ.axisLeft.axisMinimum = -currentMaxY
        }


        entriesX.add(Entry(elapsedTime, x))
        entriesY.add(Entry(elapsedTime, y))
        entriesZ.add(Entry(elapsedTime, z))

        lineDataX.notifyDataChanged()
        lineDataY.notifyDataChanged()
        lineDataZ.notifyDataChanged()

        chartX.notifyDataSetChanged()
        chartY.notifyDataSetChanged()
        chartZ.notifyDataSetChanged()

        chartX.setVisibleXRangeMaximum(100f)
        chartY.setVisibleXRangeMaximum(100f)
        chartZ.setVisibleXRangeMaximum(100f)

        chartX.invalidate()
        chartY.invalidate()
        chartZ.invalidate()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    private fun resetAll() {
        startTime = null
        pauseStartTime = 0
        totalPausedDuration = 0

        sensorManager.unregisterListener(this)

        currentMaxX = 5f
        // Resetlerken de Y ekseni başlangıç değerini 50f yapalım
        currentMaxY = 50f

        entriesX.clear()
        entriesY.clear()
        entriesZ.clear()

        chartX.data = LineData(LineDataSet(entriesX, "X-Axis Magnetic Field").apply {
            color = Color.GREEN
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartY.data = LineData(LineDataSet(entriesY, "Y-Axis Magnetic Field").apply {
            color = Color.YELLOW
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartZ.data = LineData(LineDataSet(entriesZ, "Z-Axis Magnetic Field").apply {
            color = Color.CYAN
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartX.axisLeft.axisMaximum = currentMaxY
        chartY.axisLeft.axisMaximum = currentMaxY
        chartZ.axisLeft.axisMaximum = currentMaxY

        chartX.axisLeft.axisMinimum = -currentMaxY
        chartY.axisLeft.axisMinimum = -currentMaxY
        chartZ.axisLeft.axisMinimum = -currentMaxY

        chartX.xAxis.axisMaximum = currentMaxX
        chartY.xAxis.axisMaximum = currentMaxX
        chartZ.xAxis.axisMaximum = currentMaxX

        chartX.invalidate()
        chartY.invalidate()
        chartZ.invalidate()

        Toast.makeText(this, "Data has been reset", Toast.LENGTH_SHORT).show()
    }

    private fun setupChartX() {
        chartX = findViewById(R.id.chartX)
        // Başlangıç Y ekseni değeri currentMaxY (50f) olarak ayarlandı
        chartX.axisLeft.axisMinimum = -currentMaxY
        chartX.axisLeft.axisMaximum = currentMaxY
        chartX.xAxis.axisMinimum = 0f
        chartX.xAxis.axisMaximum = currentMaxX
        chartX.axisRight.isEnabled = false
        chartX.description.isEnabled = false
        chartX.legend.isEnabled = false
        chartX.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chartX.axisLeft.textColor = Color.WHITE
        chartX.xAxis.textColor = Color.WHITE
        entriesX = ArrayList()
        lineDataSetX = LineDataSet(entriesX, "X-Axis Magnetic Field")
        lineDataSetX.color = Color.GREEN
        lineDataSetX.setDrawCircles(false)
        lineDataSetX.setDrawValues(false)
        lineDataSetX.lineWidth = 2f
        lineDataSetX.mode = LineDataSet.Mode.LINEAR
        lineDataX = LineData(lineDataSetX)
        chartX.data = lineDataX
    }

    private fun setupChartY() {
        chartY = findViewById(R.id.chartY)
        // Başlangıç Y ekseni değeri currentMaxY (50f) olarak ayarlandı
        chartY.axisLeft.axisMinimum = -currentMaxY
        chartY.axisLeft.axisMaximum = currentMaxY
        chartY.xAxis.axisMinimum = 0f
        chartY.xAxis.axisMaximum = currentMaxX
        chartY.axisRight.isEnabled = false
        chartY.description.isEnabled = false
        chartY.legend.isEnabled = false
        chartY.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chartY.axisLeft.textColor = Color.WHITE
        chartY.xAxis.textColor = Color.WHITE
        entriesY = ArrayList()
        lineDataSetY = LineDataSet(entriesY, "Y-Axis Magnetic Field")
        lineDataSetY.color = Color.YELLOW
        lineDataSetY.setDrawCircles(false)
        lineDataSetY.setDrawValues(false)
        lineDataSetY.lineWidth = 2f
        lineDataSetY.mode = LineDataSet.Mode.LINEAR
        lineDataY = LineData(lineDataSetY)
        chartY.data = lineDataY
    }

    private fun setupChartZ() {
        chartZ = findViewById(R.id.chartZ)
        // Başlangıç Y ekseni değeri currentMaxY (50f) olarak ayarlandı
        chartZ.axisLeft.axisMinimum = -currentMaxY
        chartZ.axisLeft.axisMaximum = currentMaxY
        chartZ.xAxis.axisMinimum = 0f
        chartZ.xAxis.axisMaximum = currentMaxX
        chartZ.axisRight.isEnabled = false
        chartZ.description.isEnabled = false
        chartZ.legend.isEnabled = false
        chartZ.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chartZ.axisLeft.textColor = Color.WHITE
        chartZ.xAxis.textColor = Color.WHITE
        entriesZ = ArrayList()
        lineDataSetZ = LineDataSet(entriesZ, "Z-Axis Magnetic Field")
        lineDataSetZ.color = Color.CYAN
        lineDataSetZ.setDrawCircles(false)
        lineDataSetZ.setDrawValues(false)
        lineDataSetZ.lineWidth = 2f
        lineDataSetZ.mode = LineDataSet.Mode.LINEAR
        lineDataZ = LineData(lineDataSetZ)
        chartZ.data = lineDataZ
    }
}