package com.example.realitylens

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        val listView: ListView = findViewById(R.id.historyList)

        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

        val items = HistoryStore.entries.map { entry ->
            val time = formatter.format(Date(entry.timestamp))
            "$time • ${entry.label} (${entry.confidencePercent}%)\n${entry.fact}"
        }

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            items
        )

        listView.adapter = adapter
    }
}

