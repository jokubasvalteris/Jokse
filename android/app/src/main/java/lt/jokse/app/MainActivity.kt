package lt.jokse.app

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFFF1F5F9)
                ) {
                    InvoiceScreen(onCreatePdf = { seller, buyer, item, quantity, price, number ->
                        createAndSharePdf(seller, buyer, item, quantity, price, number)
                    })
                }
            }
        }
    }

    private fun createAndSharePdf(seller: String, buyer: String, item: String, quantity: String, price: String, number: String) {
        val qty = quantity.toDoubleOrNull() ?: 0.0
        val unitPrice = price.replace(',', '.').toDoubleOrNull() ?: 0.0
        val total = qty * unitPrice
        val currency = NumberFormat.getCurrencyInstance(Locale("lt", "LT"))
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas

        fun text(value: String, x: Float, y: Float, size: Float = 12f, bold: Boolean = false) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(15, 23, 42)
                textSize = size
                typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
            }
            canvas.drawText(value.take(80), x, y, paint)
        }

        val green = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(5, 150, 105) }
        canvas.drawRect(40f, 42f, 555f, 48f, green)
        text("SĄSKAITA FAKTŪRA", 40f, 93f, 24f, true)
        text("Nr. ${number.ifBlank { "0001" }}", 40f, 121f, 14f)
        text("Data: ${SimpleDateFormat("yyyy-MM-dd", Locale("lt", "LT")).format(Date())}", 40f, 145f)
        text("PARDAVĖJAS", 40f, 205f, 11f, true)
        text(seller.ifBlank { "Nenurodyta" }, 40f, 229f)
        text("PIRKĖJAS", 315f, 205f, 11f, true)
        text(buyer.ifBlank { "Nenurodyta" }, 315f, 229f)
        canvas.drawLine(40f, 275f, 555f, 275f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.LTGRAY })
        text("Paslauga / prekė", 40f, 305f, 11f, true)
        text("Kiekis", 340f, 305f, 11f, true)
        text("Kaina", 420f, 305f, 11f, true)
        text("Suma", 490f, 305f, 11f, true)
        canvas.drawLine(40f, 316f, 555f, 316f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.LTGRAY })
        text(item.ifBlank { "Paslauga" }, 40f, 344f)
        text("$qty", 340f, 344f)
        text(currency.format(unitPrice), 420f, 344f)
        text(currency.format(total), 490f, 344f)
        canvas.drawLine(40f, 375f, 555f, 375f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.LTGRAY })
        text("Iš viso mokėti:", 340f, 415f, 14f, true)
        text(currency.format(total), 475f, 415f, 14f, true)
        text("Sugeneruota programėlėje Buhalterija", 40f, 790f, 10f)
        document.finishPage(page)

        val safeNumber = number.ifBlank { "0001" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(cacheDir, "buhalterija-saskaita-$safeNumber.pdf")
        try {
            file.outputStream().use(document::writeTo)
        } finally {
            document.close()
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Dalintis sąskaita PDF"))
    }
}

@Composable
private fun InvoiceScreen(onCreatePdf: (String, String, String, String, String, String) -> Unit) {
    var seller by rememberSaveable { mutableStateOf("") }
    var buyer by rememberSaveable { mutableStateOf("") }
    var item by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("1") }
    var price by rememberSaveable { mutableStateOf("") }
    var number by rememberSaveable { mutableStateOf("0001") }

    val qty = quantity.toDoubleOrNull() ?: 0.0
    val unitPrice = price.replace(',', '.').toDoubleOrNull() ?: 0.0
    val total = NumberFormat.getCurrencyInstance(Locale("lt", "LT")).format(qty * unitPrice)

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Buhalterija", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
        Text("Sąskaita faktūra", style = MaterialTheme.typography.titleMedium, color = Color(0xFF475569))

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Dokumento duomenys", fontWeight = FontWeight.Bold)
                EntryField("Sąskaitos numeris", number) { number = it }
                EntryField("Pardavėjas / įmonė", seller) { seller = it }
                EntryField("Pirkėjas / klientas", buyer) { buyer = it }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Paslauga arba prekė", fontWeight = FontWeight.Bold)
                EntryField("Pavadinimas", item) { item = it }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EntryField("Kiekis", quantity, Modifier.weight(1f)) { quantity = it }
                    EntryField("Vieneto kaina (€)", price, Modifier.weight(1f)) { price = it }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))) {
            Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Iš viso", color = Color.White, fontWeight = FontWeight.Bold)
                Text(total, color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
            }
        }

        Button(onClick = { onCreatePdf(seller, buyer, item, quantity, price, number) }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Text("Sukurti ir bendrinti PDF")
        }
        Text("Duomenys apdorojami šiame telefone. Prieš išrašydami dokumentą patikrinkite jo duomenis.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EntryField(label: String, value: String, modifier: Modifier = Modifier, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true
    )
}
