package com.yilmazkurt.sensorbox

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioRecord
import android.media.AudioFormat
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Process
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.yilmazkurt.sensorbox.R
import java.math.RoundingMode

class FrequencyActivity : AppCompatActivity() {

    // --- Variables for Audio Recording and Analysis ---
    private val REQUEST_RECORD_AUDIO_PERMISSION = 200
    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private val sampleRate = 44100 // Hz
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat) * 2

    private lateinit var audioBuffer: ShortArray

    // --- Chart Variables ---
    private lateinit var chartFrequency: LineChart
    private lateinit var entriesFrequency: ArrayList<Entry>
    private lateinit var lineDataSetFrequency: LineDataSet
    private lateinit var lineDataFrequency: LineData

    // --- Time and State Management ---
    private var startTime: Long? = null
    private var pauseStartTime: Long = 0L
    private var totalPausedDuration: Long = 0L
    private var isRunning = false

    // --- Chart Scaling ---
    private var currentMaxX = 5f // Initial max time for X-axis (seconds)
    private val X_AXIS_STEP_SIZE = 5f // X-axis increment (every 5 seconds)
    private var currentMaxY = 1000f // Initial max frequency for Y-axis (Hz)

    // To prevent the chart from updating too quickly
    private var lastChartUpdateTime: Long = 0
    private val CHART_UPDATE_INTERVAL_MS = 100L // Update every 100 milliseconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_frequency)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.frequency_history)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val toolbar: Toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)

        toolbar.setNavigationOnClickListener {
            stopRecording()
            finish()
        }

        checkAndRequestAudioPermission()
        setupChartFrequency()
        audioBuffer = ShortArray(bufferSize)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_start -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Microphone permission required! Please allow and try again.", Toast.LENGTH_SHORT).show()
                    return true
                }

                if (startTime == null) {
                    startTime = System.currentTimeMillis()
                } else {
                    val pauseDuration = System.currentTimeMillis() - pauseStartTime
                    totalPausedDuration += pauseDuration
                }
                pauseStartTime = 0L

                isRunning = true
                startRecording()
                Toast.makeText(this, "Frequency measurement started.", Toast.LENGTH_SHORT).show()
                true
            }
            R.id.action_stop -> {
                isRunning = false
                pauseStartTime = System.currentTimeMillis()
                stopRecording()
                Toast.makeText(this, "Frequency measurement stopped.", Toast.LENGTH_SHORT).show()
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

    override fun onPause() {
        super.onPause()
        stopRecording()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopRecording()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Microphone permission granted. You can start measurement.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Microphone permission denied. Frequency measurement not possible.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun checkAndRequestAudioPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQUEST_RECORD_AUDIO_PERMISSION)
        }
    }

    private fun startRecording() {
        if (isRecording) return

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "No microphone permission. Cannot start recording.", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Toast.makeText(this, "AudioRecord could not be initialized. Device may not support it.", Toast.LENGTH_LONG).show()
                audioRecord?.release()
                audioRecord = null
                return
            }

            audioRecord?.startRecording()
            isRecording = true

            Thread {
                Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
                while (isRecording) {
                    val readResult = audioRecord?.read(audioBuffer, 0, audioBuffer.size)
                    if (readResult != null && readResult > 0) {
                        val frequency = analyzeFrequency(audioBuffer, readResult)
                        runOnUiThread {
                            updateChart(frequency)
                        }
                    } else if (readResult == AudioRecord.ERROR_INVALID_OPERATION || readResult == AudioRecord.ERROR_BAD_VALUE || readResult == AudioRecord.ERROR) {
                        Toast.makeText(this, "Audio recording error: $readResult", Toast.LENGTH_SHORT).show()
                        stopRecording()
                        break
                    }
                }
            }.start()

        } catch (e: SecurityException) {
            Toast.makeText(this, "Microphone permission denied. Please allow from settings.", Toast.LENGTH_LONG).show()
            e.printStackTrace()
            isRecording = false
            audioRecord?.release()
            audioRecord = null
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Unknown error occurred while starting audio recording: ${e.message}", Toast.LENGTH_LONG).show()
            isRecording = false
            audioRecord?.release()
            audioRecord = null
        }
    }

    private fun stopRecording() {
        if (!isRecording) return
        isRecording = false
        audioRecord?.apply {
            if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                stop()
            }
            release()
        }
        audioRecord = null
    }

    private fun analyzeFrequency(buffer: ShortArray, bytesRead: Int): Float {
        if (bytesRead <= 0) return 0f

        var lastSign = 0
        var zeroCrossings = 0
        var firstZeroCrossingIndex = -1

        for (i in 0 until bytesRead) {
            val currentSign = if (buffer[i] > 0) 1 else if (buffer[i] < 0) -1 else 0
            if (currentSign != 0 && lastSign != 0 && currentSign != lastSign) {
                zeroCrossings++
                if (firstZeroCrossingIndex == -1) {
                    firstZeroCrossingIndex = i
                }
            }
            if (currentSign != 0) {
                lastSign = currentSign
            }
        }

        if (zeroCrossings > 1 && firstZeroCrossingIndex != -1) {
            val periodInSamples = (bytesRead.toFloat() / zeroCrossings) * 2
            if (periodInSamples > 0) {
                return sampleRate / periodInSamples
            }
        }
        return 0f
    }

    private fun updateChart(frequency: Float) {
        if (!isRunning) return

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastChartUpdateTime < CHART_UPDATE_INTERVAL_MS) {
            return
        }
        lastChartUpdateTime = currentTime

        val elapsedTime = (currentTime - (startTime ?: System.currentTimeMillis()) - totalPausedDuration).toFloat() / 1000f

        if (elapsedTime > currentMaxX) {
            currentMaxX = ((elapsedTime / X_AXIS_STEP_SIZE).toInt() + 1) * X_AXIS_STEP_SIZE
            chartFrequency.xAxis.axisMaximum = currentMaxX
        }

        if (frequency > currentMaxY) {
            currentMaxY = (frequency * 1.2f).coerceAtLeast(currentMaxY * 1.1f)
            currentMaxY = (currentMaxY / 100f).toBigDecimal().setScale(0, RoundingMode.CEILING).toFloat() * 100f
            chartFrequency.axisLeft.axisMaximum = currentMaxY
        }
        chartFrequency.axisLeft.axisMinimum = 0f

        entriesFrequency.add(Entry(elapsedTime, frequency))

        lineDataFrequency.notifyDataChanged()
        chartFrequency.notifyDataSetChanged()

        chartFrequency.moveViewToX(lineDataFrequency.entryCount.toFloat())

        chartFrequency.invalidate()

        findViewById<TextView>(R.id.textViewFrequency).text = "Frequency: %.2f Hz".format(frequency)
    }

    private fun resetAll() {
        stopRecording()

        startTime = null
        pauseStartTime = 0L
        totalPausedDuration = 0L

        currentMaxX = 5f
        currentMaxY = 1000f

        entriesFrequency.clear()

        chartFrequency.data = LineData(LineDataSet(entriesFrequency, "Frequency").apply {
            color = Color.MAGENTA
            setDrawCircles(false)
            setDrawValues(false)
            lineWidth = 2f
            mode = LineDataSet.Mode.LINEAR
        })

        chartFrequency.axisLeft.axisMaximum = currentMaxY
        chartFrequency.axisLeft.axisMinimum = 0f
        chartFrequency.xAxis.axisMaximum = currentMaxX
        chartFrequency.xAxis.axisMinimum = 0f

        chartFrequency.invalidate()
        Toast.makeText(this, "Data has been reset", Toast.LENGTH_SHORT).show()
    }

    private fun setupChartFrequency() {
        chartFrequency = findViewById(R.id.chartFrequency)

        chartFrequency.axisLeft.axisMinimum = 0f
        chartFrequency.axisLeft.axisMaximum = currentMaxY
        chartFrequency.xAxis.axisMinimum = 0f
        chartFrequency.xAxis.axisMaximum = currentMaxX

        chartFrequency.axisRight.isEnabled = false
        chartFrequency.description.isEnabled = false
        chartFrequency.legend.isEnabled = false

        chartFrequency.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chartFrequency.axisLeft.textColor = Color.WHITE
        chartFrequency.xAxis.textColor = Color.WHITE
        chartFrequency.axisLeft.textSize = 13f
        chartFrequency.xAxis.textSize = 13f
        chartFrequency.setExtraOffsets(0f, 0f, 0f, 10f)

        entriesFrequency = ArrayList()
        lineDataSetFrequency = LineDataSet(entriesFrequency, "Frequency")
        lineDataSetFrequency.color = Color.MAGENTA
        lineDataSetFrequency.setDrawCircles(false)
        lineDataSetFrequency.setDrawValues(false)
        lineDataSetFrequency.lineWidth = 2f
        lineDataSetFrequency.mode = LineDataSet.Mode.LINEAR

        lineDataFrequency = LineData(lineDataSetFrequency)
        chartFrequency.data = lineDataFrequency
    }
}
