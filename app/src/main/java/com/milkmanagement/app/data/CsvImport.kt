package com.milkmanagement.app.data

/** Parses a member list exported as CSV (Excel "Save as CSV" works directly). */
object CsvImport {

    data class MemberRow(
        val memberCode: String?,
        val name: String,
        val phone: String,
        val address: String,
        val bankName: String,
        val accountNo: String,
        val ifsc: String,
        val rate: Double?,
    )

    private fun parseLine(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < line.length) {
            val ch = line[index]
            when {
                ch == '"' && inQuotes && index + 1 < line.length && line[index + 1] == '"' -> {
                    current.append('"')
                    index++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    fields.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            index++
        }
        fields.add(current.toString().trim())
        return fields
    }

    private fun isHeader(fields: List<String>): Boolean {
        val joined = fields.joinToString(" ").lowercase()
        return joined.contains("name") && (joined.contains("member") || joined.contains("id") || joined.contains("phone") || fields.size >= 2)
    }

    fun parse(text: String): List<MemberRow> {
        val lines = text.removePrefix("\uFEFF").split(Regex("\r?\n")).filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val first = parseLine(lines.first())
        val header = if (isHeader(first)) first.map { it.lowercase() } else null
        val dataLines = if (header != null) lines.drop(1) else lines

        fun column(vararg keys: String): Int? {
            if (header == null) return null
            return header.indexOfFirst { h -> keys.any { h.contains(it) } }.takeIf { it >= 0 }
        }

        val codeCol = column("member id", "member code", "code", "id")
        val nameCol = column("name", "பெயர்")
        val phoneCol = column("phone", "mobile", "தொலைபேசி")
        val addressCol = column("address", "முகவரி")
        val bankCol = column("bank", "வங்கி")
        val accountCol = column("account", "a/c", "கணக்கு")
        val ifscCol = column("ifsc")
        val rateCol = column("rate", "price", "விலை")

        return dataLines.mapNotNull { line ->
            val fields = parseLine(line)
            fun value(col: Int?): String =
                if (col != null && col < fields.size) fields[col] else ""

            val name = if (nameCol != null) value(nameCol) else fields.getOrElse(1) { "" }
            if (name.isBlank()) return@mapNotNull null
            MemberRow(
                memberCode = (if (codeCol != null) value(codeCol) else fields.getOrElse(0) { "" }).ifBlank { null },
                name = name,
                phone = if (phoneCol != null) value(phoneCol) else fields.getOrElse(2) { "" },
                address = if (addressCol != null) value(addressCol) else fields.getOrElse(3) { "" },
                bankName = if (bankCol != null) value(bankCol) else fields.getOrElse(4) { "" },
                accountNo = if (accountCol != null) value(accountCol) else fields.getOrElse(5) { "" },
                ifsc = if (ifscCol != null) value(ifscCol) else fields.getOrElse(6) { "" },
                rate = (if (rateCol != null) value(rateCol) else fields.getOrElse(7) { "" })
                    .toDoubleOrNull(),
            )
        }
    }
}
