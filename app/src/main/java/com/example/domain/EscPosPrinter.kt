package com.example.domain

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.KotTicket
import com.example.data.PrinterConfig
import com.example.data.PrinterConnectionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object EscPosPrinter {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")
    private const val CONNECT_TIMEOUT_MS = 4000

    sealed class PrintResult {
        data class Success(val message: String) : PrintResult()
        data class Failure(val error: String) : PrintResult()
    }

    data class PairedBtDevice(val name: String, val address: String)

    fun buildKotTicketText(kot: KotTicket, paperWidthMm: Int): String {
        val width = if (paperWidthMm <= 58) 32 else 42
        val eq = "=".repeat(width)
        val sep = "-".repeat(width)
        val sb = StringBuilder()

        fun center(text: String): String {
            val t = text.take(width)
            val pad = ((width - t.length) / 2).coerceAtLeast(0)
            return " ".repeat(pad) + t
        }

        fun pair(left: String, right: String): String {
            val maxLeft = (width - right.length - 1).coerceAtLeast(1)
            val l = left.take(maxLeft)
            val spaces = (width - l.length - right.length).coerceAtLeast(1)
            return l + " ".repeat(spaces) + right
        }

        sb.appendLine(center("*** KITCHEN ORDER TICKET ***"))
        sb.appendLine(center(kot.restaurantName.uppercase()))
        sb.appendLine(eq)
        sb.appendLine(pair("KOT #${kot.kotNumber}", SimpleDateFormat("hh:mm a", Locale.US).format(Date(kot.timestampMs))))
        sb.appendLine(pair("ORDER: ${kot.orderLabel}", SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(kot.timestampMs))))
        if (kot.waiterName.isNotBlank()) {
            sb.appendLine("Staff: ${kot.waiterName}".take(width))
        }
        sb.appendLine(eq)
        sb.appendLine(pair("ITEM", "QTY"))
        sb.appendLine(sep)

        for (line in kot.items) {
            sb.appendLine(pair(line.item.name, "x${line.quantity}"))
            if (line.item.kotStation.isNotBlank()) {
                sb.appendLine("  [Station: ${line.item.kotStation}]".take(width))
            }
            if (line.selectedModifiers.isNotEmpty()) {
                sb.appendLine("  >> ${line.selectedModifiers.joinToString(", ")}".take(width))
            }
        }
        sb.appendLine(sep)
        sb.appendLine(pair("Total Items", kot.items.sumOf { it.quantity }.toString()))
        sb.appendLine(eq)
        sb.appendLine(center("PREPARE FRESH · THANK YOU"))
        return sb.toString()
    }

    fun buildTestSlipText(printer: PrinterConfig): String {
        val width = if (printer.paperWidthMm <= 58) 32 else 42
        val eq = "=".repeat(width)
        val sb = StringBuilder()
        sb.appendLine(eq)
        sb.appendLine("  LEDGERPOS TEST PRINT")
        sb.appendLine(eq)
        sb.appendLine("Printer : ${printer.name}")
        sb.appendLine("Role    : ${printer.role.label}")
        sb.appendLine("Mode    : ${printer.connectionType.label}")
        sb.appendLine("Target  : ${printer.endpointSummary}")
        sb.appendLine("Paper   : ${printer.paperWidthMm}mm")
        sb.appendLine("Time    : ${SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.US).format(Date())}")
        sb.appendLine(eq)
        sb.appendLine("Printer connection OK!")
        sb.appendLine()
        return sb.toString()
    }

    private fun wrapAsEscPosBytes(text: String, boldHeader: Boolean = true): ByteArray {
        val out = ByteArrayOutputStream()
        // ESC @ - Initialize printer
        out.write(byteArrayOf(0x1B, 0x40))
        if (boldHeader) {
            // ESC E 1 - Bold ON for first line
            val lines = text.lines()
            if (lines.isNotEmpty()) {
                out.write(byteArrayOf(0x1B, 0x45, 0x01))
                out.write((lines.first() + "\n").toByteArray(Charsets.UTF_8))
                out.write(byteArrayOf(0x1B, 0x45, 0x00))
                if (lines.size > 1) {
                    out.write(lines.drop(1).joinToString("\n").toByteArray(Charsets.UTF_8))
                }
            }
        } else {
            out.write(text.toByteArray(Charsets.UTF_8))
        }
        // Feed 4 lines + partial cut (GS V 66 0)
        out.write("\n\n\n\n".toByteArray(Charsets.UTF_8))
        out.write(byteArrayOf(0x1D, 0x56, 0x42, 0x00))
        return out.toByteArray()
    }

    suspend fun sendRawPrint(
        context: Context,
        printer: PrinterConfig,
        plainText: String,
        jobLabel: String
    ): PrintResult = withContext(Dispatchers.IO) {
        val bytes = wrapAsEscPosBytes(plainText)
        when (printer.connectionType) {
            PrinterConnectionType.NETWORK_TCP -> sendTcp(printer.ipAddress.trim(), printer.port, bytes, printer.name)
            PrinterConnectionType.BLUETOOTH -> sendBluetooth(context, printer.bluetoothMac.trim(), bytes, printer.name)
            PrinterConnectionType.SYSTEM_PRINT -> {
                withContext(Dispatchers.Main) {
                    printViaSystemDialog(context, jobLabel, plainText, printer.paperWidthMm)
                }
                PrintResult.Success("Opened system print dialog for ${printer.name}")
            }
        }
    }

    private fun sendTcp(host: String, port: Int, data: ByteArray, name: String): PrintResult {
        if (host.isBlank()) return PrintResult.Failure("Printer IP address is empty.")
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = CONNECT_TIMEOUT_MS
                socket.getOutputStream().use { stream ->
                    stream.write(data)
                    stream.flush()
                }
            }
            PrintResult.Success("Printed on $name ($host:$port)")
        } catch (e: Exception) {
            PrintResult.Failure("Could not reach $name ($host:$port): ${e.localizedMessage ?: "Connection failed"}")
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendBluetooth(context: Context, mac: String, data: ByteArray, name: String): PrintResult {
        if (mac.isBlank()) return PrintResult.Failure("No Bluetooth printer selected.")
        return try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter: BluetoothAdapter = manager?.adapter
                ?: return PrintResult.Failure("Bluetooth is not available on this device.")
            if (!adapter.isEnabled) {
                return PrintResult.Failure("Bluetooth is turned off. Please enable Bluetooth.")
            }
            val device = adapter.getRemoteDevice(mac)
            device.createRfcommSocketToServiceRecord(SPP_UUID).use { socket ->
                adapter.cancelDiscovery()
                socket.connect()
                socket.outputStream.use { stream ->
                    stream.write(data)
                    stream.flush()
                }
            }
            PrintResult.Success("Printed via Bluetooth on $name")
        } catch (e: SecurityException) {
            PrintResult.Failure("Bluetooth permission required. Grant Nearby Devices permission.")
        } catch (e: Exception) {
            PrintResult.Failure("Bluetooth print failed for $name: ${e.localizedMessage ?: "Check pairing"}")
        }
    }

    @SuppressLint("MissingPermission")
    fun listPairedBluetoothPrinters(context: Context): List<PairedBtDevice> {
        return try {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = manager?.adapter ?: return emptyList()
            if (!adapter.isEnabled) return emptyList()
            adapter.bondedDevices.orEmpty().map {
                PairedBtDevice(name = it.name ?: "Bluetooth Device", address = it.address)
            }.sortedBy { it.name }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun printViaSystemDialog(
        context: Context,
        jobName: String,
        plainText: String,
        paperWidthMm: Int
    ) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val adapter = view.createPrintDocumentAdapter("LedgerPOS_$jobName")
                val attrs = PrintAttributes.Builder()
                    .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                    .build()
                printManager?.print("LedgerPOS_$jobName", adapter, attrs)
            }
        }
        val escaped = plainText
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        val fontSizePx = if (paperWidthMm <= 58) 12 else 13
        val html = """
            <html>
              <body style="font-family: monospace; font-size: ${fontSizePx}px; white-space: pre; padding: 12px; color: #111;">
$escaped
              </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }
}
