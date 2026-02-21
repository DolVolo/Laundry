package com.example.laundry

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ReceiptActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_receipt)

        val receiptTextView: TextView = findViewById(R.id.receiptTextView)
        val dailyIncomeTextView: TextView = findViewById(R.id.dailyIncomeTextView)
        val saveButton: Button = findViewById(R.id.saveButton)
        val backButton: Button = findViewById(R.id.backButton)
        val exitButton: Button = findViewById(R.id.exitButton)

        val customerName = intent.getStringExtra("customer_name") ?: "-"
        val weight = intent.getDoubleExtra("weight", 0.0)
        val priceRate = intent.getDoubleExtra("price_rate", 0.0)
        val totalPrice = intent.getDoubleExtra("total_price", 0.0)
        val pieceCount = intent.getIntExtra("piece_count", 0)
        val pieceList = intent.getStringExtra("piece_list") ?: ""
        val serviceType = intent.getStringExtra("service_type") ?: "-"

        receiptTextView.text = getString(
            R.string.calculate_result,
            customerName,
            weight,
            priceRate,
            totalPrice,
            pieceCount,
            pieceList
        )

        val prefs = getSharedPreferences("laundry_prefs", Context.MODE_PRIVATE)
        val dailyIncome = prefs.getFloat("daily_income", 0f)
        dailyIncomeTextView.text = getString(R.string.current_daily_income, dailyIncome)

        Log.d("LaundryApp", "Open receipt of customer=$customerName total=$totalPrice")

        saveButton.setOnClickListener {
            val newDailyIncome = prefs.getFloat("daily_income", 0f).toDouble() + totalPrice
            prefs.edit()
                .putString("last_customer", customerName)
                .putFloat("daily_income", newDailyIncome.toFloat())
                .apply()

            dailyIncomeTextView.text = getString(R.string.current_daily_income, newDailyIncome)
            Toast.makeText(this, getString(R.string.saved_income, newDailyIncome), Toast.LENGTH_SHORT).show()
            Log.d("LaundryApp", "Saved data: customer=$customerName dailyIncome=$newDailyIncome")
        }

        backButton.setOnClickListener {
            finish()
        }

        exitButton.setOnClickListener {
            finishAffinity()
        }
    }
}