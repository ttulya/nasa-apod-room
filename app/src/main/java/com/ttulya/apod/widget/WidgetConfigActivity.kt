package com.ttulya.apod.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ttulya.apod.ui.theme.ApodTheme
import com.ttulya.apod.ui.tr
import com.ttulya.apod.ui.LocalAtlasLanguage
import androidx.compose.runtime.CompositionLocalProvider
import java.time.LocalDate
import java.time.ZoneId

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val today = LocalDate.now(ZoneId.of("America/New_York"))
        val saved = WidgetStore.load(this, id, today)
        setContent {
            CompositionLocalProvider(LocalAtlasLanguage provides getSharedPreferences("atlas_settings", MODE_PRIVATE).getString("language", "ru") .orEmpty()) {
                ApodTheme {
                WidgetConfig(
                    initial = saved,
                    today = today,
                    onSave = { followsToday, month, day ->
                        WidgetStore.save(this, id, followsToday, month, day, today)
                        ApodWidgetProvider.refresh(this, id)
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                        finish()
                    }
                )
            }
            }
        }
    }
}

@Composable
private fun WidgetConfig(
    initial: WidgetSelection,
    today: LocalDate,
    onSave: (Boolean, Int, Int) -> Unit
) {
    var followsToday by remember { mutableStateOf(initial.followsToday) }
    var month by remember { mutableStateOf(initial.month.toString()) }
    var day by remember { mutableStateOf(initial.day.toString()) }
    val monthValue = month.toIntOrNull()
    val dayValue = day.toIntOrNull()
    val valid = followsToday || (monthValue != null && dayValue != null &&
        latestApodDate(monthValue, dayValue, today) != null)

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(tr("Виджет NASA"), style = MaterialTheme.typography.headlineMedium)
        Text(tr("Показывайте снимок дня или сравнивайте один день в разных годах."))
        Row {
            RadioButton(selected = followsToday, onClick = { followsToday = true })
            Text(tr("Сегодня"), modifier = Modifier.padding(top = 12.dp))
        }
        Row {
            RadioButton(selected = !followsToday, onClick = { followsToday = false })
            Text(tr("Выбранный день"), modifier = Modifier.padding(top = 12.dp))
        }
        if (!followsToday) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = day,
                    onValueChange = { day = it.filter(Char::isDigit).take(2) },
                    label = { Text(tr("День")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = month,
                    onValueChange = { month = it.filter(Char::isDigit).take(2) },
                    label = { Text(tr("Месяц")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            if (!valid) Text(tr("Введите существующую дату."), color = MaterialTheme.colorScheme.error)
        }
        Text(tr("Стрелки на виджете переключают годы. Для 29 февраля будут показаны только високосные годы."))
        Button(
            enabled = valid,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                onSave(followsToday, if (followsToday) today.monthValue else monthValue!!,
                    if (followsToday) today.dayOfMonth else dayValue!!)
            }
        ) { Text(tr("Сохранить")) }
    }
}
