package com.yilmazkurt.sensorbox

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.yilmazkurt.sensorbox.R

class MainActivity : AppCompatActivity() {

    data class SensorItem(
        val name: String,
        val iconResId: Int,
        val activityClass: Class<*>,
        val description: String
    )

    private val sensors = listOf(
        SensorItem("Accelerometer", R.drawable.accelerometer_sensor, AccelerometerActivity::class.java, "Measures acceleration in the X, Y, and Z axes."),
        SensorItem("Gyroscope", R.drawable.gyroscope_sensor, GyroscopeActivity::class.java, "Detects angular velocity changes of the device."),
        SensorItem("Light Sensor", R.drawable.light_sensor, LightSensorActivity::class.java, "Measures ambient light level (in lux)."),
        SensorItem("Magnetometer", R.drawable.magnetic_sensor, MagnetometerActivity::class.java, "Measures interaction with the magnetic field."),
        SensorItem("Step Counter", R.drawable.step_counter, StepCounterActivity::class.java, "Counts your steps using the accelerometer."),
        SensorItem("Frequency History", R.drawable.frequency_sensor, FrequencyActivity::class.java, "Analyzes the frequency changes of a single tone."),
        SensorItem("Proximity Sensor", R.drawable.proximity_sensor, ProximitySensorActivity::class.java, "Get data from proximity sensor")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<Toolbar>(R.id.topAppBar)
        setSupportActionBar(toolbar)

        val container = findViewById<LinearLayout>(R.id.sensorCardContainer)
        val inflater = LayoutInflater.from(this)

        for (sensor in sensors) {

            val cardView = inflater.inflate(R.layout.sensor_card_layout, container, false)
            val icon = cardView.findViewById<ImageView>(R.id.sensor_icon)
            val name = cardView.findViewById<TextView>(R.id.sensor_name)
            val description = cardView.findViewById<TextView>(R.id.sensor_description)

            icon.setImageResource(sensor.iconResId)
            name.text = sensor.name
            description.text = sensor.description
            description.visibility = View.VISIBLE

            cardView.setOnClickListener {
                val intent = Intent(this, sensor.activityClass)
                startActivity(intent)
            }

            container.addView(cardView)
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.popup_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.app_info -> {
                showAppInfoDialog()
                true
            }
            R.id.device_info -> {
                showDeviceInfoDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    @SuppressLint("SetTextI18n")
    private fun showAppInfoDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_layout, null)

        val titleTextView = dialogView.findViewById<TextView>(R.id.dialogTitle)
        val messageTextView = dialogView.findViewById<TextView>(R.id.dialogMessage)

        titleTextView.text = "About the App"
        messageTextView.text = """
        This app was developed as a preliminary project for the Smart Health Monitoring System.
    
        It is designed to collect data from basic sensors and present it to the user.
    """.trimIndent()


        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("Tamam", null)
            .show()
    }

    @SuppressLint("SetTextI18n")
    private fun showDeviceInfoDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_layout, null)

        val titleTextView = dialogView.findViewById<TextView>(R.id.dialogTitle)
        val messageTextView = dialogView.findViewById<TextView>(R.id.dialogMessage)

        titleTextView.text = "Device Information"
        messageTextView.text = """
        Brand        : ${Build.BRAND}
        Model        : ${Build.MODEL}
        Manufacturer : ${Build.MANUFACTURER}
        Device       : ${Build.DEVICE}
        Hardware     : ${Build.HARDWARE}
        CPU          : ${Build.SUPPORTED_ABIS.joinToString(", ")}
        Android Version : ${Build.VERSION.RELEASE}
        SDK Version  : ${Build.VERSION.SDK_INT}
        ID           : ${Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)}
    """.trimIndent()


        AlertDialog.Builder(this)
            .setView(dialogView)
            .setPositiveButton("Tamam", null)
            .show()
    }
}
