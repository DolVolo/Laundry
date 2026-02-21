package com.example.laundry

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {
    private lateinit var customerNameEditText: EditText
    private lateinit var weightEditText: EditText
    private lateinit var pieceCountEditText: EditText
    private lateinit var serviceTypeGroup: RadioGroup

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastShakeTime = 0L
    private var lastCalculatedTotal = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySavedLanguage()
        setContentView(R.layout.activity_main)

        customerNameEditText = findViewById(R.id.customerNameEditText)
        weightEditText = findViewById(R.id.weightEditText)
        pieceCountEditText = findViewById(R.id.pieceCountEditText)
        serviceTypeGroup = findViewById(R.id.serviceTypeGroup)

        val calculateButton: Button = findViewById(R.id.calculateButton)
        val languageButton: Button = findViewById(R.id.languageButton)
        val exitButton: Button = findViewById(R.id.exitButton)

        val prefs = getSharedPreferences("laundry_prefs", Context.MODE_PRIVATE)
        customerNameEditText.setText(prefs.getString("last_customer", ""))

        calculateButton.setOnClickListener {
            val customerName = customerNameEditText.text.toString().trim()
            val weight = weightEditText.text.toString().toDoubleOrNull()
            val pieceCount = pieceCountEditText.text.toString().toIntOrNull() ?: 0

            if (customerName.isEmpty() || weight == null || pieceCount <= 0) {
                Toast.makeText(this, getString(R.string.invalid_input), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isDryClean = serviceTypeGroup.checkedRadioButtonId == R.id.dryCleanRadio
            val priceRate = if (isDryClean) 80.0 else 45.0
            val totalPrice = weight * priceRate
            lastCalculatedTotal = totalPrice

            val pieceList = StringBuilder()
            for (index in 1..pieceCount) {
                pieceList.append(getString(R.string.piece_item, index)).append("\n")
            }

            Log.d("LaundryApp", "Calculated total=$totalPrice for customer=$customerName")
            playSuccessSound()

            val receiptIntent = Intent(this, ReceiptActivity::class.java).apply {
                putExtra("customer_name", customerName)
                putExtra("weight", weight)
                putExtra("price_rate", priceRate)
                putExtra("total_price", totalPrice)
                putExtra("piece_count", pieceCount)
                putExtra("piece_list", pieceList.toString().trim())
                putExtra("service_type", if (isDryClean) getString(R.string.dry_clean) else getString(R.string.normal_wash))
            }
            startActivity(receiptIntent)
        }

        languageButton.setOnClickListener {
            val currentLang = AppCompatDelegate.getApplicationLocales()[0]?.language ?: "en"
            val targetLang = if (currentLang == "th") "en" else "th"
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(targetLang))
            prefs.edit().putString("language", targetLang).apply()
        }

        exitButton.setOnClickListener {
            finishAffinity()
        }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val acceleration = sqrt((x * x + y * y + z * z).toDouble())

        if (acceleration > 15) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTime > 1200) {
                clearInputs()
                lastShakeTime = now
                Log.d("LaundryApp", "Shake detected: cleared all inputs")
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    private fun clearInputs() {
        customerNameEditText.text.clear()
        weightEditText.text.clear()
        pieceCountEditText.text.clear()
        serviceTypeGroup.check(R.id.normalWashRadio)
        Toast.makeText(this, getString(R.string.shake_cleared), Toast.LENGTH_SHORT).show()
    }

    private fun playSuccessSound() {
        val mediaPlayer = MediaPlayer.create(this, R.raw.cash_register)
        mediaPlayer.setOnCompletionListener {
            it.release()
        }
        mediaPlayer.start()
    }

    private fun applySavedLanguage() {
        val prefs = getSharedPreferences("laundry_prefs", Context.MODE_PRIVATE)
        val savedLanguage = prefs.getString("language", "en") ?: "en"
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(savedLanguage))
    }
}