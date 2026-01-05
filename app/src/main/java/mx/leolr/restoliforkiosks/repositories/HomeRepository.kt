package mx.leolr.restoliforkiosks.repositories

import android.util.Log
import kotlinx.coroutines.flow.Flow
import mx.leolr.restoliforkiosks.database.dao.MediaDAO
import mx.leolr.restoliforkiosks.database.entities.MediaEntity
import mx.leolr.restoliforkiosks.net.NetworkProvider
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import java.util.Locale

class HomeRepository(private val network: NetworkProvider, private val mediaDao: MediaDAO) {
    private val currentDate = LocalDate.now()

    fun getHomeImages(): Flow<List<String>> {
        val day = currentDate.dayOfWeek
            .getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-MX")).lowercase()
        Log.d("TAG_CAROUSEL", "dia: $day")
        return mediaDao.getCurrentHomeImages(day)
    }

}