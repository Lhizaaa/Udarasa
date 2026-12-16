package com.udarasa.app.testutil

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Membaca `strings.xml` langsung (test JVM tanpa Robolectric) agar test dapat memeriksa teks UI.
 * Direktori kerja test = modul `app`. [text] memetakan id `R.string` ke teks lewat refleksi nama field.
 */
object StringsXml {

    val strings: Map<String, String> by lazy {
        val file = File("src/main/res/values/strings.xml")
        require(file.exists()) { "strings.xml tidak ditemukan dari ${File(".").absolutePath}" }
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        (0 until nodes.length).associate { index ->
            val node = nodes.item(index)
            node.attributes.getNamedItem("name").nodeValue to node.textContent
        }
    }

    private val namesById: Map<Int, String> by lazy {
        com.udarasa.app.R.string::class.java.fields.associate { it.getInt(null) to it.name }
    }

    /** Teks untuk id `R.string`, mis. `StringsXml.text(R.string.risk_level_low)` → "Aman". */
    fun text(id: Int): String {
        val name = requireNotNull(namesById[id]) { "id $id bukan R.string" }
        return requireNotNull(strings[name]) { "$name tidak ada di strings.xml" }
    }
}
