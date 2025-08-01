package com.yilmazkurt.sensorbox

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.yilmazkurt.sensorbox.R

class ProximitySensorActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null
    private lateinit var checkBox: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proximity)

        // Toolbar ayarları
        val toolbar: Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener {
            sensorManager.unregisterListener(this)
            finish()
        }

        checkBox = findViewById(R.id.proximityCheckBox)

        // Sensör tanımı
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)

        if (proximitySensor == null) {
            checkBox.text = "Proximity sensor not found."
            checkBox.isEnabled = false
        }

        proximitySensor?.let {
            val info = """
        Sensor Name: ${it.name}
        Vendor: ${it.vendor}
        Max Range: ${it.maximumRange} cm
        Resolution: ${it.resolution} cm
        """.trimIndent()
            val textViewSensorInfo = findViewById<TextView>(R.id.textViewSensorInfo)
            textViewSensorInfo.text = info
        }
    }

    override fun onResume() {
        super.onResume()
        proximitySensor?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val distance = event.values[0]
        val maxRange = proximitySensor?.maximumRange ?: 0f

        if (distance < maxRange) {
            checkBox.isChecked = true
            checkBox.text = "Proximity: Object Detected"
        } else {
            checkBox.isChecked = false
            checkBox.text = "Proximity: Clear"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}
