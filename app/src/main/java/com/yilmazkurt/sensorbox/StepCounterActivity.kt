package com.yilmazkurt.sensorbox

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
import com.yilmazkurt.sensorbox.R

class StepCounterActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private lateinit var tvStepCount: TextView

    private var stepCount = 0
    private var isRunning = false
    private var lastStepTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step_counter)

        tvStepCount = findViewById(R.id.tvStepCount)

        val toolbar = findViewById<Toolbar>(R.id.topAppBar)
        setSupportActionBar(toolbar)
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_start -> {
                    isRunning = true
                    Toast.makeText(this, "Step counter started.", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.action_stop -> {
                    Toast.makeText(this, "Step counter stopped.", Toast.LENGTH_SHORT).show()
                    isRunning = false
                    true
                }
                R.id.action_reset -> {
                    Toast.makeText(this, "Counter reset.", Toast.LENGTH_SHORT).show()
                    stepCount = 0
                    tvStepCount.text = "Steps: $stepCount"
                    true
                }
                else -> false
            }
        }

        toolbar.setNavigationOnClickListener {
            sensorManager.unregisterListener(this)
            finish()
        }

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_start -> {
                isRunning = true
                true
            }
            R.id.action_stop -> {
                isRunning = false
                true
            }
            R.id.action_reset -> {
                stepCount = 0
                tvStepCount.text = "Steps: $stepCount"
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!isRunning || event == null) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val magnitude = Math.sqrt((x * x + y * y + z * z).toDouble())
        val now = System.currentTimeMillis()

        if (magnitude > 11.5 && now - lastStepTime > 400) {
            stepCount++
            lastStepTime = now
            tvStepCount.text = "Steps: $stepCount"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
