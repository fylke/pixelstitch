package dev.pixelstitch.data

import android.content.Context
import android.graphics.Color
import org.json.JSONObject

internal fun loadDmcThreads(context: Context): List<PaletteColor> {
    val catalog =
        context.assets
            .open("dmc-floss.json")
            .bufferedReader()
            .use { JSONObject(it.readText()) }
    val entries = catalog.getJSONArray("colors")
    require(entries.length() == catalog.getInt("count")) { "DMC catalog count does not match its entries" }
    return buildList(entries.length()) {
        for (index in 0 until entries.length()) {
            val entry = entries.getJSONObject(index)
            add(
                PaletteColor(
                    id = index,
                    name = entry.getString("name"),
                    argb = Color.parseColor(entry.getString("hex")),
                    symbol = entry.getString("code"),
                ),
            )
        }
    }
}
