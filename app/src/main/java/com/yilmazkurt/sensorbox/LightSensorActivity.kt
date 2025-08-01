package com.yilmazkurt.sensorbox

import android.annotation.SuppressLint
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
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

// Işık sensörü ekranını temsil eden aktivite
class LightSensorActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var lightSensor: Sensor? = null

    private var isRunning = false
    private var startTime: Long? = null
    private var pauseStartTime: Long = 0L
    private var totalPausedDuration: Long = 0L

    private lateinit var chartLux: LineChart
    private lateinit var lineDataLux: LineData
    private lateinit var entriesLux: MutableList<Entry>

    private var currentMaxX = 10f
    private var currentMaxY = 100f

    private var lastUpdateTime = 0L
    private val updateInterval = 50L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_light_sensor)

        // Sistem çubuğu boşluklarını ayarla
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.lightSensor)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupToolbar()

        val toolbar: Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener {
            sensorManager.unregisterListener(this)
            finish()
        }

        // Sensörleri al
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        // Grafik ayarları
        chartLux = findViewById(R.id.chartLight)
        entriesLux = mutableListOf()

        chartLux.axisLeft.textColor = Color.WHITE
        chartLux.axisRight.textColor = Color.WHITE
        chartLux.xAxis.textColor = Color.WHITE
        chartLux.legend.textColor = Color.WHITE
        chartLux.description.textColor = Color.WHITE

        val dataSetLux = LineDataSet(entriesLux, "Lux").apply {
            color = Color.YELLOW
            setDrawCircles(false)
            lineWidth = 2f
        }

        lineDataLux = LineData(dataSetLux)
        chartLux.data = lineDataLux

        chartLux.description.isEnabled = false
        chartLux.axisRight.isEnabled = false
        chartLux.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chartLux.xAxis.axisMinimum = 0f
        chartLux.xAxis.axisMaximum = currentMaxX
        chartLux.axisLeft.axisMaximum = currentMaxY
        chartLux.axisLeft.axisMinimum = 0f
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_LIGHT || !isRunning) return

        val currentTimeMillis = System.currentTimeMillis()
        if (currentTimeMillis - lastUpdateTime < updateInterval) return
        lastUpdateTime = currentTimeMillis

        val lux = event.values[0]
        findViewById<TextView>(R.id.textViewLight).text = "Light: %.2f lx".format(lux)

        val elapsedTime = (currentTimeMillis - startTime!! - totalPausedDuration).toFloat() / 1000f

        // X ekseni uzatılması gerekiyorsa
        if (elapsedTime > currentMaxX) {
            currentMaxX *= 2
            chartLux.xAxis.axisMaximum = currentMaxX
        }

        // Y ekseni uzatılması gerekiyorsa
        if (lux > currentMaxY) {
            while (lux > currentMaxY) currentMaxY *= 2
            chartLux.axisLeft.axisMaximum = currentMaxY
        }

        entriesLux.add(Entry(elapsedTime, lux))
        lineDataLux.notifyDataChanged()
        chartLux.notifyDataSetChanged()
        chartLux.setVisibleXRangeMaximum(100f)
        chartLux.invalidate()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Gerekirse burada doğruluk değişiklikleri işlenebilir
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_start -> {
                startSensor()
                true
            }
            R.id.action_stop -> {
                stopSensor()
                true
            }
            R.id.action_reset -> {
                resetAll()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupToolbar() {
        val toolbar = findViewById<Toolbar>(R.id.topAppBar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(true)
    }

    private fun startSensor() {
        if (!isRunning) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_UI)

            // İlk başlatma anı ayarlanır
            if (startTime == null) {
                startTime = System.currentTimeMillis()
            }

            // Duraklama sonrası devam ettiyse toplam süreye eklenir
            if (pauseStartTime != 0L) {
                totalPausedDuration += System.currentTimeMillis() - pauseStartTime
                pauseStartTime = 0L
            }

            isRunning = true
        }
    }

    private fun stopSensor() {
        if (isRunning) {
            sensorManager.unregisterListener(this)
            pauseStartTime = System.currentTimeMillis()
            isRunning = false
        }
    }

    private fun resetAll() {
        entriesLux.clear()
        lineDataLux.notifyDataChanged()
        chartLux.data.notifyDataChanged()
        chartLux.notifyDataSetChanged()

        startTime = null
        pauseStartTime = 0L
        totalPausedDuration = 0L
        currentMaxX = 10f
        currentMaxY = 100f

        findViewById<TextView>(R.id.textViewLight).text = "Light: - lx"

        chartLux.xAxis.axisMaximum = currentMaxX
        chartLux.axisLeft.axisMaximum = currentMaxY

        chartLux.invalidate()
    }

    override fun onResume() {
        super.onResume()
        if (isRunning) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_UI)
            totalPausedDuration += System.currentTimeMillis() - pauseStartTime
        }
    }

    override fun onPause() {
        super.onPause()
        if (isRunning) {
            sensorManager.unregisterListener(this)
            pauseStartTime = System.currentTimeMillis()
        }
    }
}
