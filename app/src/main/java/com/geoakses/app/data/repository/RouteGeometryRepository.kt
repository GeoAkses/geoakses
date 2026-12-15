package com.geoakses.app.data.repository

import android.content.Context
import android.graphics.Color
import com.geoakses.app.data.model.Route
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteGeometryRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val memoryCache = ConcurrentHashMap<String, List<GeoPoint>>()
    private val diskMutex = Mutex()
    private val networkSemaphore = Semaphore(3)
    private var diskLoaded = false

    private val cacheFile: File
        get() = File(context.filesDir, "bandung_road_polylines_v1.json")

    fun getInitialWaypoints(route: Route): List<GeoPoint> {
        memoryCache[route.id]?.let { if (it.size >= 2) return it }
        return getOrderedWaypoints(route)
    }

    suspend fun getSnappedPolyline(route: Route): List<GeoPoint> {
        ensureDiskCacheLoaded()
        memoryCache[route.id]?.let { if (it.size >= 2) return it }

        val waypoints = getOrderedWaypoints(route)
        if (waypoints.size < 2) return waypoints

        // Jalur kereta api menggunakan koordinat rel langsung (bukan rute jalan raya)
        if (route.id.startsWith("KAI", ignoreCase = true)) {
            memoryCache[route.id] = waypoints
            return waypoints
        }

        val snapped = fetchOsrmRoadGeometry(waypoints)
        return if (snapped.size >= 2) {
            memoryCache[route.id] = snapped
            saveToDiskCache(route.id, snapped)
            snapped
        } else {
            waypoints
        }
    }

    fun getRouteStrokeColor(route: Route): Int {
        val palette = when {
            route.id.startsWith("KAI", ignoreCase = true) -> listOf(
                "#F59E0B", "#FB923C", "#FBBF24", "#D97706"
            )
            route.id.startsWith("TMB", ignoreCase = true) -> listOf(
                "#22C55E", "#10B981", "#34D399", "#059669", "#84CC16", "#16A34A", "#4ADE80"
            )
            route.id.startsWith("MJT", ignoreCase = true) -> listOf(
                "#3B82F6", "#6366F1", "#2563EB", "#8B5CF6", "#0EA5E9", "#4F46E5", "#60A5FA"
            )
            else -> listOf(
                "#38BDF8", "#F43F5E", "#A855F7", "#EC4899", "#14B8A6",
                "#F97316", "#06B6D4", "#EAB308", "#8B5CF6", "#10B981",
                "#FB7185", "#2DD4BF", "#60A5FA", "#C084FC", "#FACC15"
            )
        }
        val index = (route.id.hashCode() and 0x7FFFFFFF) % palette.size
        return try {
            Color.parseColor(palette[index])
        } catch (_: Exception) {
            route.getParsedColor()
        }
    }

    private suspend fun ensureDiskCacheLoaded() {
        if (diskLoaded) return
        diskMutex.withLock {
            if (diskLoaded) return
            withContext(Dispatchers.IO) {
                try {
                    val file = cacheFile
                    if (file.exists()) {
                        val root = JSONObject(file.readText())
                        val keys = root.keys()
                        while (keys.hasNext()) {
                            val routeId = keys.next()
                            val arr = root.optJSONArray(routeId) ?: continue
                            val points = ArrayList<GeoPoint>(arr.length())
                            for (i in 0 until arr.length()) {
                                val pair = arr.optJSONArray(i) ?: continue
                                if (pair.length() >= 2) {
                                    points.add(GeoPoint(pair.getDouble(0), pair.getDouble(1)))
                                }
                            }
                            if (points.size >= 2) {
                                memoryCache[routeId] = points
                            }
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    diskLoaded = true
                }
            }
        }
    }

    private suspend fun saveToDiskCache(routeId: String, points: List<GeoPoint>) {
        diskMutex.withLock {
            withContext(Dispatchers.IO) {
                try {
                    val file = cacheFile
                    val root = if (file.exists()) {
                        runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
                    } else {
                        JSONObject()
                    }
                    val arr = JSONArray()
                    points.forEach { pt ->
                        arr.put(JSONArray().apply {
                            put(pt.latitude)
                            put(pt.longitude)
                        })
                    }
                    root.put(routeId, arr)
                    file.writeText(root.toString())
                } catch (_: Exception) {
                }
            }
        }
    }

    private suspend fun fetchOsrmRoadGeometry(waypoints: List<GeoPoint>): List<GeoPoint> {
        return networkSemaphore.withPermit {
            withContext(Dispatchers.IO) {
                try {
                    val coordString = waypoints.joinToString(";") { pt ->
                        String.format(Locale.US, "%.6f,%.6f", pt.longitude, pt.latitude)
                    }
                    val url = "https://router.project-osrm.org/route/v1/driving/$coordString?overview=full&geometries=geojson"
                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "GeoAkses-Bandung/1.0")
                        .build()

                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@withContext emptyList()
                        val body = response.body?.string() ?: return@withContext emptyList()
                        val json = JSONObject(body)
                        val routes = json.optJSONArray("routes") ?: return@withContext emptyList()
                        if (routes.length() == 0) return@withContext emptyList()

                        val geometry = routes.getJSONObject(0).getJSONObject("geometry")
                        val coordinates = geometry.getJSONArray("coordinates")
                        val result = ArrayList<GeoPoint>(coordinates.length())
                        for (i in 0 until coordinates.length()) {
                            val coord = coordinates.getJSONArray(i)
                            val lon = coord.getDouble(0)
                            val lat = coord.getDouble(1)
                            result.add(GeoPoint(lat, lon))
                        }
                        result
                    }
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }
    }

    private fun getOrderedWaypoints(route: Route): List<GeoPoint> {
        // Titik referensi koordinat halte, terminal, & persimpangan utama Bandung Raya
        val abdulMuis = GeoPoint(-6.9255, 107.6063)
        val cicaheum = GeoPoint(-6.9016, 107.6562)
        val dago = GeoPoint(-6.8679, 107.6190)
        val ledeng = GeoPoint(-6.8594, 107.5947)
        val elang = GeoPoint(-6.9152, 107.5718)
        val leuwipanjang = GeoPoint(-6.9458, 107.5950)
        val stasiunHall = GeoPoint(-6.9145, 107.6033)
        val stasiunBandung = GeoPoint(-6.9126, 107.6024)
        val stasiunKiaracondong = GeoPoint(-6.9250, 107.6462)
        val alunAlun = GeoPoint(-6.9218, 107.6071)
        val ciroyom = GeoPoint(-6.9122, 107.5882)
        val antapani = GeoPoint(-6.9149, 107.6612)
        val cibiru = GeoPoint(-6.9355, 107.7176)
        val cibeureum = GeoPoint(-6.9142, 107.5618)
        val sarijadi = GeoPoint(-6.8745, 107.5768)
        val gunungBatu = GeoPoint(-6.8935, 107.5678)
        val summarecon = GeoPoint(-6.9558, 107.6945)
        val gedebage = GeoPoint(-6.9432, 107.6924)
        val soreang = GeoPoint(-7.0245, 107.5197)
        val kotaBaruParahyangan = GeoPoint(-6.8587, 107.4754)
        val cimahi = GeoPoint(-6.8722, 107.5422)
        val baleendah = GeoPoint(-7.0052, 107.6305)
        val bec = GeoPoint(-6.9082, 107.6105)
        val dipatiukur = GeoPoint(-6.8895, 107.6152)
        val jatinangor = GeoPoint(-6.9328, 107.7715)
        val majalaya = GeoPoint(-7.0494, 107.7574)
        val simpangSoettaKiaracondong = GeoPoint(-6.9465, 107.6418)
        val pasarBaru = GeoPoint(-6.9178, 107.6038)
        val cicadas = GeoPoint(-6.9073, 107.6414)
        val sadangSerang = GeoPoint(-6.8855, 107.6258)
        val ciumbuleuit = GeoPoint(-6.8758, 107.6042)
        val cibaduyut = GeoPoint(-6.9575, 107.5932)
        val ciwastra = GeoPoint(-6.9562, 107.6635)
        val margahayuRaya = GeoPoint(-6.9475, 107.6665)
        val riungBandung = GeoPoint(-6.9478, 107.6852)
        val caringin = GeoPoint(-6.9368, 107.5778)
        val ujungberung = GeoPoint(-6.9145, 107.7018)
        val panghegar = GeoPoint(-6.9235, 107.6895)
        val bumiAsri = GeoPoint(-6.9245, 107.5655)
        val cikudapateuh = GeoPoint(-6.9185, 107.6295)
        val sederhana = GeoPoint(-6.8885, 107.5968)
        val buahbatu = GeoPoint(-6.9482, 107.6335)
        val cijerah = GeoPoint(-6.9215, 107.5675)
        val cimindi = GeoPoint(-6.8955, 107.5575)
        val cisitu = GeoPoint(-6.8825, 107.6115)
        val tegallega = GeoPoint(-6.9355, 107.6045)
        val melongAsih = GeoPoint(-6.9285, 107.5625)
        val sekemirung = GeoPoint(-6.8775, 107.6275)
        val panyileukan = GeoPoint(-6.9332, 107.7115)
        val karangSetra = GeoPoint(-6.8785, 107.5955)

        // Titik antara (via) agar rute mengikuti koridor jalan yang benar
        val karapitan = GeoPoint(-6.9252, 107.6168)
        val binong = GeoPoint(-6.9288, 107.6375)
        val merdeka = GeoPoint(-6.9135, 107.6108)
        val jlAceh = GeoPoint(-6.9112, 107.6245)
        val jlRiau = GeoPoint(-6.9065, 107.6175)
        val sukajadi = GeoPoint(-6.8865, 107.5962)
        val jamika = GeoPoint(-6.9215, 107.5895)
        val gasibu = GeoPoint(-6.9005, 107.6188)
        val cihampelas = GeoPoint(-6.8955, 107.6045)
        val laswi = GeoPoint(-6.9235, 107.6285)
        val pasteur = GeoPoint(-6.8942, 107.5865)
        val jlJakarta = GeoPoint(-6.9165, 107.6372)
        val braga = GeoPoint(-6.9165, 107.6095)
        val suryaSumantri = GeoPoint(-6.8835, 107.5812)
        val padalarangRel = GeoPoint(-6.8425, 107.4975)
        val cimahiRel = GeoPoint(-6.8855, 107.5355)
        val cicalengkaRel = GeoPoint(-6.9825, 107.8345)

        return when (route.id) {
            // 1. BUS KOTA (TMB & MJT)
            "TMB-K1" -> listOf(cibiru, gedebage, simpangSoettaKiaracondong, buahbatu, leuwipanjang, caringin, cibeureum)
            "TMB-K2" -> listOf(cicaheum, cicadas, karapitan, alunAlun, elang, cibeureum)
            "TMB-K3" -> listOf(cicaheum, gasibu, pasteur, suryaSumantri, sarijadi)
            "TMB-K4" -> listOf(antapani, jlJakarta, laswi, tegallega, leuwipanjang)
            "TMB-K5" -> listOf(antapani, jlJakarta, braga, stasiunHall)
            "TMB-F1" -> listOf(stasiunHall, pasteur, gunungBatu)
            "TMB-F2" -> listOf(summarecon, gedebage, simpangSoettaKiaracondong, leuwipanjang, cibeureum)

            "MJT-1" -> listOf(leuwipanjang, GeoPoint(-6.9685, 107.5765), soreang)
            "MJT-2" -> listOf(alunAlun, cibeureum, cimahi, padalarangRel, kotaBaruParahyangan)
            "MJT-3" -> listOf(baleendah, GeoPoint(-6.9865, 107.6255), buahbatu, karapitan, bec)
            "MJT-4" -> listOf(leuwipanjang, tegallega, merdeka, dipatiukur, dago)
            "MJT-5" -> listOf(dipatiukur, gasibu, buahbatu, GeoPoint(-6.9388, 107.7525), jatinangor)
            "MJT-6" -> listOf(leuwipanjang, buahbatu, GeoPoint(-6.9765, 107.6385), GeoPoint(-7.0345, 107.7055), majalaya)
            "MJT-FD1" -> listOf(simpangSoettaKiaracondong, stasiunKiaracondong, cikudapateuh, pasarBaru)
            "MJT-FD2" -> listOf(cicadas, cikudapateuh, alunAlun, elang)

            // 2. ANGKOT BANDUNG
            "ANG-01A" -> listOf(abdulMuis, karapitan, binong, stasiunKiaracondong, cicaheum)
            "ANG-01B" -> listOf(abdulMuis, merdeka, jlAceh, cicadas, cicaheum)
            "ANG-02" -> listOf(abdulMuis, merdeka, jlRiau, dipatiukur, dago)
            "ANG-03" -> listOf(abdulMuis, stasiunBandung, sukajadi, ledeng)
            "ANG-04" -> listOf(abdulMuis, jamika, elang)
            "ANG-05" -> listOf(cicaheum, gasibu, cihampelas, ledeng)
            "ANG-06" -> listOf(cicaheum, gasibu, stasiunBandung, ciroyom)
            "ANG-07" -> listOf(cicaheum, stasiunKiaracondong, buahbatu, ciwastra)
            "ANG-08" -> listOf(cicaheum, stasiunKiaracondong, simpangSoettaKiaracondong, leuwipanjang, cibaduyut)
            "ANG-09" -> listOf(stasiunHall, merdeka, dipatiukur, dago)
            "ANG-10" -> listOf(stasiunHall, braga, jlRiau, gasibu, sadangSerang)
            "ANG-11A" -> listOf(stasiunHall, sukajadi, ciumbuleuit)
            "ANG-11B" -> listOf(stasiunHall, merdeka, cihampelas, ciumbuleuit)
            "ANG-12" -> listOf(stasiunHall, alunAlun, karapitan, simpangSoettaKiaracondong, gedebage)
            "ANG-13" -> listOf(stasiunHall, sukajadi, suryaSumantri, sarijadi)
            "ANG-14" -> listOf(stasiunHall, pasteur, gunungBatu)
            "ANG-15" -> listOf(margahayuRaya, buahbatu, laswi, gasibu, ledeng)
            "ANG-16" -> listOf(riungBandung, simpangSoettaKiaracondong, stasiunKiaracondong, gasibu, dago)
            "ANG-17" -> listOf(caringin, jamika, merdeka, dipatiukur, dago)
            "ANG-18" -> listOf(panghegar, ujungberung, cicaheum, gasibu, dipatiukur)
            "ANG-19" -> listOf(ciroyom, sukajadi, ledeng, sarijadi)
            "ANG-20" -> listOf(ciroyom, elang, cibeureum, bumiAsri)
            "ANG-21" -> listOf(ciroyom, stasiunHall, alunAlun, karapitan, cikudapateuh)
            "ANG-22" -> listOf(sederhana, cihampelas, merdeka, karapitan, buahbatu)
            "ANG-23" -> listOf(sederhana, pasteur, ciroyom, elang, cijerah)
            "ANG-24" -> listOf(sederhana, suryaSumantri, gunungBatu, cimindi)
            "ANG-25" -> listOf(ciwastra, margahayuRaya, gedebage, ujungberung)
            "ANG-26" -> listOf(cisitu, cihampelas, alunAlun, tegallega)
            "ANG-27" -> listOf(cijerah, cibeureum, leuwipanjang, buahbatu, ciwastra)
            "ANG-28" -> listOf(elang, leuwipanjang, simpangSoettaKiaracondong, gedebage, ujungberung)
            "ANG-30" -> listOf(elang, cijerah, melongAsih)
            "ANG-31" -> listOf(antapani, jlJakarta, gasibu, pasteur, ciroyom)
            "ANG-32" -> listOf(cicadas, karapitan, alunAlun, elang)
            "ANG-33" -> listOf(sekemirung, gasibu, cicaheum, ujungberung, panyileukan)
            "ANG-34" -> listOf(sadangSerang, dipatiukur, merdeka, jamika, caringin)
            "ANG-35" -> listOf(cibaduyut, leuwipanjang, stasiunBandung, sukajadi, karangSetra)

            // 3. KERETA API ANTARKOTA (KORIDOR REL PT KAI DAOP 2 BANDUNG)
            "KAI-BD-GMR", "KAI-BD-SMT", "KAI-BD-PWT" -> listOf(
                stasiunBandung, ciroyom, cimahiRel, padalarangRel
            )
            "KAI-BD-SGU", "KAI-BD-SLO", "KAI-BD-ML", "KAI-BD-BJR" -> listOf(
                stasiunBandung, cikudapateuh, stasiunKiaracondong, gedebage, cicalengkaRel
            )
            "KAI-KAC-BL", "KAI-KAC-SGU", "KAI-KAC-KTA" -> listOf(
                stasiunKiaracondong, gedebage, cicalengkaRel
            )
            "KAI-KAC-PSE" -> listOf(
                cicalengkaRel, gedebage, stasiunKiaracondong, cikudapateuh, stasiunBandung, cimahiRel, padalarangRel
            )

            else -> route.stops.map { GeoPoint(it.latitude, it.longitude) }
        }
    }
}