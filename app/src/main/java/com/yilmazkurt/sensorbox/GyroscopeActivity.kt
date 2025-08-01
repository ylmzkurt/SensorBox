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

class GyroscopeActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var gyroscope: Sensor? = null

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
    private var currentMaxY = 10f

    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gyroscope)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.gyroscope)) { v, insets ->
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
        callChartX()
        callChartY()
        callChartZ()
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
                    val pauseDuration = System.currentTimeMillis() - pauseStartTime!!
                    totalPausedDuration += pauseDuration
                    pauseStartTime = null
                }

                isRunning = true

                gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
                gyroscope?.let {
                    sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                    Toast.makeText(this, "Gyroscope started", Toast.LENGTH_SHORT).show()
                } ?: run {
                    Toast.makeText(this, "Gyroscope sensor not found", Toast.LENGTH_SHORT).show()
                }
                true
            }
            R.id.action_stop -> {
                isRunning = false
                pauseStartTime = System.currentTimeMillis()
                sensorManager.unregisterListener(this)
                Toast.makeText(this, "Gyroscope stopped", Toast.LENGTH_SHORT).show()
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
        if (event?.sensor?.type != Sensor.TYPE_GYROSCOPE || !isRunning) return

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

        val maxValue = maxOf(x, y, z)
        if (maxValue > currentMaxY) {
            while (maxValue > currentMaxY) currentMaxY *= 2
            chartX.axisLeft.axisMaximum = currentMaxY
            chartY.axisLeft.axisMaximum = currentMaxY
            chartZ.axisLeft.axisMaximum = currentMaxY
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
        currentMaxY = 10f

        entriesX.clear()
        entriesY.clear()
        entriesZ.clear()

        chartX.data = LineData(LineDataSet(entriesX, "Rotation on X-Axis").apply {
            color = Color.GREEN
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartY.data = LineData(LineDataSet(entriesY, "Rotation on Y-Axis").apply {
            color = Color.YELLOW
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartZ.data = LineData(LineDataSet(entriesZ, "Rotation on Z-Axis").apply {
            color = Color.CYAN
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartX.axisLeft.axisMaximum = currentMaxY
        chartY.axisLeft.axisMaximum = currentMaxY
        chartZ.axisLeft.axisMaximum = currentMaxY

        chartX.xAxis.axisMaximum = currentMaxX
        chartY.xAxis.axisMaximum = currentMaxX
        chartZ.xAxis.axisMaximum = currentMaxX

        chartX.invalidate()
        chartY.invalidate()
        chartZ.invalidate()

        Toast.makeText(this, "Data has been reset", Toast.LENGTH_SHORT).show()
    }

    private fun callChartX() {
        chartX = findViewById(R.id.chartX)
        chartX.axisLeft.axisMinimum = -5f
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
        lineDataSetX = LineDataSet(entriesX, "Rotation on X-Axis")
        lineDataSetX.color = Color.GREEN
        lineDataSetX.setDrawCircles(false)
        lineDataSetX.setDrawValues(false)
        lineDataSetX.lineWidth = 2f
        lineDataSetX.mode = LineDataSet.Mode.LINEAR
        lineDataX = LineData(lineDataSetX)
        chartX.data = lineDataX
    }

    private fun callChartY() {
        chartY = findViewById(R.id.chartY)
        chartY.axisLeft.axisMinimum = -5f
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
        lineDataSetY = LineDataSet(entriesY, "Rotation on Y-Axis")
        lineDataSetY.color = Color.YELLOW
        lineDataSetY.setDrawCircles(false)
        lineDataSetY.setDrawValues(false)
        lineDataSetY.lineWidth = 2f
        lineDataSetY.mode = LineDataSet.Mode.LINEAR
        lineDataY = LineData(lineDataSetY)
        chartY.data = lineDataY
    }

    private fun callChartZ() {
        chartZ = findViewById(R.id.chartZ)
        chartZ.axisLeft.axisMinimum = -5f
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
        lineDataSetZ = LineDataSet(entriesZ, "Rotation on Z-Axis")
        lineDataSetZ.color = Color.CYAN
        lineDataSetZ.setDrawCircles(false)
        lineDataSetZ.setDrawValues(false)
        lineDataSetZ.lineWidth = 2f
        lineDataSetZ.mode = LineDataSet.Mode.LINEAR
        lineDataZ = LineData(lineDataSetZ)
        chartZ.data = lineDataZ
    }
}
