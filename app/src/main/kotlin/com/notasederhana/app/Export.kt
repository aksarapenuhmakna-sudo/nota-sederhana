package com.notasederhana.app

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.ByteArrayOutputStream

/** Membuat berkas laporan penjualan bulanan tanpa library tambahan. */
object Export {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    /** Format SpreadsheetML 2003 (.xls) yang bisa dibuka Excel/WPS tanpa dependency. */
    fun xls(title: String, rows: List<Receipt>, count: Int, total: Long): ByteArray {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\"?>\n")
        sb.append("<?mso-application progid=\"Excel.Sheet\"?>\n")
        sb.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\" ")
        sb.append("xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">\n")
        sb.append("<Styles>")
        sb.append("<Style ss:ID=\"t\"><Font ss:Bold=\"1\" ss:Size=\"14\"/></Style>")
        sb.append("<Style ss:ID=\"h\"><Font ss:Bold=\"1\"/>")
        sb.append("<Interior ss:Color=\"#DDE3E8\" ss:Pattern=\"Solid\"/></Style>")
        sb.append("<Style ss:ID=\"f\"><Font ss:Bold=\"1\"/></Style>")
        sb.append("</Styles>\n")
        sb.append("<Worksheet ss:Name=\"Laporan\"><Table>")
        sb.append("<Column ss:Width=\"110\"/><Column ss:Width=\"90\"/><Column ss:Width=\"200\"/>")
        sb.append("<Row ss:Height=\"24\"><Cell ss:MergeAcross=\"2\" ss:StyleID=\"t\">")
        sb.append("<Data ss:Type=\"String\">").append(esc(title)).append("</Data></Cell></Row>")
        sb.append("<Row/>")
        sb.append("<Row><Cell ss:StyleID=\"h\"><Data ss:Type=\"String\">Nomor Nota</Data></Cell>")
        sb.append("<Cell ss:StyleID=\"h\"><Data ss:Type=\"String\">Tanggal</Data></Cell>")
        sb.append("<Cell ss:StyleID=\"h\"><Data ss:Type=\"String\">Nama Pembeli</Data></Cell></Row>")
        for (r in rows) {
            sb.append("<Row><Cell><Data ss:Type=\"String\">").append(esc(r.no)).append("</Data></Cell>")
            sb.append("<Cell><Data ss:Type=\"String\">").append(fmtDateShort(r.date)).append("</Data></Cell>")
            sb.append("<Cell><Data ss:Type=\"String\">").append(esc(r.buyerName)).append("</Data></Cell></Row>")
        }
        sb.append("<Row/>")
        sb.append("<Row><Cell ss:StyleID=\"f\"><Data ss:Type=\"String\">Jumlah Transaksi</Data></Cell>")
        sb.append("<Cell><Data ss:Type=\"Number\">").append(count).append("</Data></Cell></Row>")
        sb.append("<Row><Cell ss:StyleID=\"f\"><Data ss:Type=\"String\">Total Penjualan</Data></Cell>")
        sb.append("<Cell><Data ss:Type=\"String\">").append(esc(rp(total))).append("</Data></Cell></Row>")
        sb.append("</Table></Worksheet></Workbook>")
        return sb.toString().toByteArray(Charsets.UTF_8)
    }

    fun pdf(title: String, rows: List<Receipt>, count: Int, total: Long): ByteArray {
        val doc = PdfDocument()

        val titlePaint = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 16f
            color = Color.BLACK
        }
        val headPaint = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 11f
            color = Color.BLACK
        }
        val cellPaint = Paint().apply {
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = 11f
            color = Color.BLACK
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#5B6B78")
            strokeWidth = 0.8f
        }

        val xNo = MARGIN
        val xDate = MARGIN + 150f
        val xName = MARGIN + 255f
        val xEnd = PAGE_W - MARGIN

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
        var canvas = page.canvas
        var y = MARGIN + 10f

        fun newPage() {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            canvas = page.canvas
            y = MARGIN + 10f
        }

        fun columnHeader() {
            canvas.drawText("Nomor Nota", xNo, y, headPaint)
            canvas.drawText("Tanggal", xDate, y, headPaint)
            canvas.drawText("Nama Pembeli", xName, y, headPaint)
            y += 7f
            canvas.drawLine(MARGIN, y, xEnd, y, linePaint)
            y += 18f
        }

        canvas.drawText(title, MARGIN, y, titlePaint)
        y += 22f
        canvas.drawLine(MARGIN, y, xEnd, y, linePaint)
        y += 22f
        columnHeader()

        for (r in rows) {
            if (y > PAGE_H - MARGIN - 70) {
                newPage()
                columnHeader()
            }
            canvas.drawText(r.no, xNo, y, cellPaint)
            canvas.drawText(fmtDateShort(r.date), xDate, y, cellPaint)
            canvas.drawText(r.buyerName.take(38), xName, y, cellPaint)
            y += 18f
        }

        if (y > PAGE_H - MARGIN - 70) {
            newPage()
            columnHeader()
        }
        y += 16f
        canvas.drawText("Jumlah Transaksi: $count", xName, y, headPaint)
        y += 20f
        canvas.drawText("Total Penjualan: ${rp(total)}", xName, y, headPaint)

        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }
}
