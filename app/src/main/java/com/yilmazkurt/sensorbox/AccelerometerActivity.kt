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
import android.widget.Toolbar
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.yilmazkurt.sensorbox.R


class AccelerometerActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private lateinit var chartX: LineChart
    private lateinit var chartY: LineChart
    private lateinit var chartZ: LineChart

    var currentMaxY = 10f
    var currentMaxX = 5f

    private var startTime: Long? = null
    private var pauseStartTime: Long? = null
    private var totalPausedDuration: Long = 0L


    private lateinit var entriesX: ArrayList<Entry>
    private lateinit var lineDataSetX: LineDataSet
    private lateinit var lineDataX: LineData

    private lateinit var entriesY: ArrayList<Entry>
    private lateinit var lineDataSetY: LineDataSet
    private lateinit var lineDataY: LineData

    private lateinit var entriesZ: ArrayList<Entry>
    private lateinit var lineDataSetZ: LineDataSet
    private lateinit var lineDataZ: LineData


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_accelerometer)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.accelerometer)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        callChartX()
        callChartY()
        callChartZ()

        val toolbar: androidx.appcompat.widget.Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)

        // Geri butonu için listener
        toolbar.setNavigationOnClickListener {
            // Ölçüm durdurulmalı (dinleyici iptali)
            sensorManager.unregisterListener(this)

            // Anasayfaya dön
            finish()
        }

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
                    // Durdurulmuştu, tekrar başlatılıyor
                    val pauseDuration = System.currentTimeMillis() - pauseStartTime!!
                    totalPausedDuration += pauseDuration
                    pauseStartTime = null
                }

                accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

                if (accelerometer != null) {

                    sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
                    Toast.makeText(this, "Accelerometer initialized.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Accelerometer sensor not found.", Toast.LENGTH_SHORT).show()
                }
                true
            }

            R.id.action_stop -> {
                pauseStartTime = System.currentTimeMillis()

                // BURASI EKSİKTİ
                sensorManager.unregisterListener(this)

                Toast.makeText(this, "Accelerometer stopped.", Toast.LENGTH_SHORT).show()
                true
            }

            R.id.action_reset -> {
                resetAll()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return

        val xValue = event.values[0] // X yönündeki ivme
        val yValue = event.values[1] // Y yönündeki ivme
        val zValue = event.values[2] // Z yönündeki ivme

        val textViewXYZ = findViewById<TextView>(R.id.textViewXYZ)
        textViewXYZ.text = "X: %.2f   Y: %.2f   Z: %.2f".format(xValue, yValue, zValue)

        //  Geçen süre
        val currentTime = System.currentTimeMillis()
        val elapsedTime = (currentTime - startTime!! - totalPausedDuration).toFloat() / 1000f

        // Zaman güncelle (hepsi için ortak)
        if (elapsedTime > currentMaxX) {
            currentMaxX *= 2

            chartX.xAxis.axisMaximum = currentMaxX
            chartY.xAxis.axisMaximum = currentMaxX
            chartZ.xAxis.axisMaximum = currentMaxX
        }

        // Eğer herhangi bir ivme değeri mevcut sınırdan büyükse (X, Y veya Z)
        val maxValue = maxOf(xValue, yValue, zValue)
        if (maxValue > currentMaxY) {
            while (maxValue > currentMaxY) {
                currentMaxY *= 2
            }

            chartX.axisLeft.axisMaximum = currentMaxY
            chartY.axisLeft.axisMaximum = currentMaxY
            chartZ.axisLeft.axisMaximum = currentMaxY
        }


        // GRAFİĞE NOKTA EKLE
        entriesX.add(Entry(elapsedTime, xValue))
        lineDataSetX.notifyDataSetChanged()
        lineDataX.notifyDataChanged()
        chartX.notifyDataSetChanged()

        chartX.invalidate() // Ekranı güncelle


        entriesY.add(Entry(elapsedTime, yValue))
        lineDataSetY.notifyDataSetChanged()
        lineDataY.notifyDataChanged()
        chartY.notifyDataSetChanged()

        chartY.invalidate()


        entriesZ.add(Entry(elapsedTime, zValue))
        lineDataSetZ.notifyDataSetChanged()
        lineDataZ.notifyDataChanged()
        chartZ.notifyDataSetChanged()

        chartZ.invalidate()


        chartX.setExtraOffsets(0f, 0f, 0f, 10f)  // Alt boşluk
        chartY.setExtraOffsets(0f, 0f, 0f, 10f)
        chartZ.setExtraOffsets(0f, 0f, 0f, 10f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {

    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    private fun callChartX() {
        chartX = findViewById(R.id.chartX)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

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
        chartX.axisLeft.textSize = 13f
        chartX.xAxis.textSize = 13f
        chartX.setExtraOffsets(0f, 0f, 0f, 10f)


        entriesX = ArrayList()
        lineDataSetX = LineDataSet(entriesX, "X Axis Acceleration")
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
        chartY.axisLeft.textSize = 14f
        chartY.xAxis.textSize = 14f


        entriesY = ArrayList()
        lineDataSetY = LineDataSet(entriesY, "Y Axis Acceleration")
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
        chartZ.axisLeft.textSize = 14f
        chartZ.xAxis.textSize = 14f


        entriesZ = ArrayList()
        lineDataSetZ = LineDataSet(entriesZ, "Z Axis Acceleration")
        lineDataSetZ.color = Color.CYAN
        lineDataSetZ.setDrawCircles(false)
        lineDataSetZ.setDrawValues(false)
        lineDataSetZ.lineWidth = 2f
        lineDataSetZ.mode = LineDataSet.Mode.LINEAR

        lineDataZ = LineData(lineDataSetZ)
        chartZ.data = lineDataZ
    }

    private fun resetAll() {
        // Zaman yönetimini sıfırla
        startTime = null
        pauseStartTime = 0
        totalPausedDuration = 0

        // Sensörü durdur
        sensorManager.unregisterListener(this)

        // Grafik limitlerini sıfırla
        currentMaxX = 5f
        currentMaxY = 10f

        // Veri listelerini temizle
        entriesX.clear()
        entriesY.clear()
        entriesZ.clear()

        // Yeni boş veri setlerini ata
        chartX.data = LineData(LineDataSet(entriesX, "X Axis Acceleration").apply {
            color = Color.GREEN
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartY.data = LineData(LineDataSet(entriesY, "Y Axis Acceleration").apply {
            color = Color.YELLOW
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartZ.data = LineData(LineDataSet(entriesZ, "Z Axis Acceleration").apply {
            color = Color.CYAN
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        // Grafik limitlerini sıfırdan ayarla
        chartX.axisLeft.axisMaximum = currentMaxY
        chartY.axisLeft.axisMaximum = currentMaxY
        chartZ.axisLeft.axisMaximum = currentMaxY

        chartX.xAxis.axisMaximum = currentMaxX
        chartY.xAxis.axisMaximum = currentMaxX
        chartZ.xAxis.axisMaximum = currentMaxX

        // Grafikleri güncelle
        chartX.invalidate()
        chartY.invalidate()
        chartZ.invalidate()

        Toast.makeText(this, "Data has been reset", Toast.LENGTH_SHORT).show()
    }

}