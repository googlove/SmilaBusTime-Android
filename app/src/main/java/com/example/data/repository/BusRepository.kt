package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.models.*
import com.example.widget.SmilaBusWidgetProvider
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class BusRepository(private val context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("smilabus_prefs", Context.MODE_PRIVATE)

    private val cityRouteIds = setOf(
        "3", "4", "5", "17", "30", "32", "34", "39", "40", "41", "48", "49"
    )

    private val suburbanPrices = mapOf(
        "309" to Pair("30 ₴", null),
        "155" to Pair("30 ₴", null),
        "154" to Pair("від 40 ₴", null),
        "153" to Pair("від 47,5 ₴", "Перевізник: МЕРКУЛОВ В.Л. ФОП"),
        "152" to Pair("від 25 ₴", "Ціна по Смілі: 20 грн"),
        "151" to Pair("від 20 ₴", null),
        "150" to Pair("від 25-30 ₴", "До кінцевої: 30 грн. По Смілі: 20 грн."),
        "141" to Pair("від 25 ₴", null),
        "140" to Pair("від 45 ₴", null),
        "139" to Pair("від 25 ₴", "ч/з с. Холоднянське, М. Смілянка, Тернівка, Попівка. До с. Санжариха: 25 грн. По місту: 20 грн."),
        "137" to Pair("від 30 ₴", null),
        "136" to Pair("від 45 ₴", null),
        "129" to Pair("від 50 ₴", null),
        "126" to Pair("від 82 ₴", "ч/з с. Ротмістрівка, с. Ташлик, с. Самгородок"),
        "123" to Pair("від 50 ₴", "ч/з с. Ротмістрівка"),
        "302" to Pair("до Черкас: 120 ₴", "По Смілі: 20 грн | По Черкасам: 33 грн")
    )

    private var cachedRoutes: List<BusRoute>? = null
    private var cachedInfo: AppInfoData? = null

    fun getBusRoutes(): List<BusRoute> {
        cachedRoutes?.let { return it }
        val routes = mutableListOf<BusRoute>()
        try {
            val jsonString = context.assets.open("data.json").bufferedReader().use { it.readText() }
            val array = JSONArray(jsonString)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id", "")
                val number = obj.optString("number", id)
                val title = obj.optString("title", "")
                val color = obj.optString("color", "#007DD6")
                val mapIframeSrc = obj.optString("mapIframeSrc").takeIf { it.isNotEmpty() }

                val routesList = mutableListOf<RouteDirection>()
                val routesArray = obj.optJSONArray("routes")
                if (routesArray != null) {
                    for (r in 0 until routesArray.length()) {
                        val routeObj = routesArray.getJSONObject(r)
                        val dir = routeObj.optString("direction", "")
                        val wd = routeObj.optString("workDays").takeIf { it.isNotEmpty() }

                        val stopsList = mutableListOf<StopTimes>()
                        val stopsArray = routeObj.optJSONArray("stops")
                        if (stopsArray != null) {
                            for (s in 0 until stopsArray.length()) {
                                val sObj = stopsArray.getJSONObject(s)
                                val sName = sObj.optString("name", "")
                                val timesList = mutableListOf<String>()
                                val timesArr = sObj.optJSONArray("times")
                                if (timesArr != null) {
                                    for (t in 0 until timesArr.length()) {
                                        timesList.add(timesArr.getString(t))
                                    }
                                }
                                stopsList.add(StopTimes(sName, timesList))
                            }
                        }
                        routesList.add(RouteDirection(dir, wd, stopsList))
                    }
                }

                var dirRoutesData: DirectionRoutesData? = null
                val dirObj = obj.optJSONObject("directionRoutes")
                if (dirObj != null) {
                    val fObj = dirObj.optJSONObject("forward")
                    val bObj = dirObj.optJSONObject("backward")
                    dirRoutesData = DirectionRoutesData(
                        forward = parseDirectionData(fObj),
                        backward = parseDirectionData(bObj)
                    )
                }

                val isUrban = cityRouteIds.contains(number)
                val (fare, fareNote) = if (isUrban) {
                    Pair("20 ₴", null)
                } else {
                    suburbanPrices[number] ?: Pair("Приміський", null)
                }

                routes.add(
                    BusRoute(
                        id = id,
                        number = number,
                        title = title,
                        color = color,
                        mapIframeSrc = mapIframeSrc,
                        routes = routesList,
                        directionRoutes = dirRoutesData,
                        isUrban = isUrban,
                        fare = fare,
                        fareNote = fareNote
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        cachedRoutes = routes
        return routes
    }

    private fun parseDirectionData(obj: JSONObject?): DirectionData? {
        if (obj == null) return null
        val name = obj.optString("name", "")
        val wd = obj.optString("workDays").takeIf { it.isNotEmpty() }
        val depList = mutableListOf<String>()
        val depArr = obj.optJSONArray("departureTimes")
        if (depArr != null) {
            for (i in 0 until depArr.length()) {
                depList.add(depArr.getString(i))
            }
        }
        val stopsList = mutableListOf<DirectionStop>()
        val stopsArr = obj.optJSONArray("stops")
        if (stopsArr != null) {
            for (i in 0 until stopsArr.length()) {
                val sObj = stopsArr.getJSONObject(i)
                stopsList.add(
                    DirectionStop(
                        name = sObj.optString("name", ""),
                        offsetMin = sObj.optInt("offsetMin", 0)
                    )
                )
            }
        }
        return DirectionData(name, wd, depList, stopsList)
    }

    fun getAppInfo(): AppInfoData {
        cachedInfo?.let { return it }
        try {
            val jsonString = context.assets.open("info.json").bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)

            val gObj = root.getJSONObject("generalInfo")
            val gTitle = gObj.optString("title", "Загальна інформація")
            val faresList = mutableListOf<InfoItem>()
            val faresArr = gObj.optJSONArray("busFares")
            if (faresArr != null) {
                for (i in 0 until faresArr.length()) {
                    val item = faresArr.getJSONObject(i)
                    faresList.add(InfoItem(item.optString("icon", "💰"), item.optString("text", "")))
                }
            }
            val privList = mutableListOf<InfoItem>()
            val privArr = gObj.optJSONArray("privileges")
            if (privArr != null) {
                for (i in 0 until privArr.length()) {
                    val item = privArr.getJSONObject(i)
                    privList.add(InfoItem(item.optString("icon", "🎖️"), item.optString("text", "")))
                }
            }
            val generalInfo = GeneralInfo(gTitle, faresList, privList)

            val pObj = root.getJSONObject("poputka")
            val pTitle = pObj.optString("title", "Попутка")
            val pPrice = pObj.optString("price", "100 грн")
            val routesList = mutableListOf<PoputkaRouteItem>()
            val rArr = pObj.optJSONArray("routes")
            if (rArr != null) {
                for (i in 0 until rArr.length()) {
                    val item = rArr.getJSONObject(i)
                    routesList.add(
                        PoputkaRouteItem(
                            city = item.optString("city", ""),
                            start = item.optString("start", ""),
                            end = item.optString("end", "")
                        )
                    )
                }
            }
            val linksList = mutableListOf<PoputkaLinkItem>()
            val lArr = pObj.optJSONArray("links")
            if (lArr != null) {
                for (i in 0 until lArr.length()) {
                    val item = lArr.getJSONObject(i)
                    linksList.add(
                        PoputkaLinkItem(
                            name = item.optString("name", ""),
                            url = item.optString("url", ""),
                            iconType = if (item.optString("icon").contains("viber")) "viber" else "telegram"
                        )
                    )
                }
            }
            val poputka = PoputkaInfo(pTitle, pPrice, routesList, linksList)
            val info = AppInfoData(generalInfo, poputka)
            cachedInfo = info
            return info
        } catch (e: Exception) {
            e.printStackTrace()
            return AppInfoData(
                GeneralInfo("Загальна інформація", emptyList(), emptyList()),
                PoputkaInfo("Попутка", "100 грн", emptyList(), emptyList())
            )
        }
    }

    // --- Favorites ---
    fun getFavorites(): Set<String> {
        return prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()
    }

    fun isFavorite(busNumber: String): Boolean {
        return getFavorites().contains(busNumber)
    }

    fun toggleFavorite(busNumber: String): Boolean {
        val current = getFavorites().toMutableSet()
        val willBeFav = !current.contains(busNumber)
        if (willBeFav) current.add(busNumber) else current.remove(busNumber)
        prefs.edit().putStringSet("favorites", current).apply()
        SmilaBusWidgetProvider.requestUpdate(context)
        return willBeFav
    }

    // --- Home & Work Commuter Stops ---
    fun getHomeStop(): String? = prefs.getString("home_stop", null)?.takeIf { it.isNotBlank() }

    fun setHomeStop(stop: String?) {
        prefs.edit().putString("home_stop", stop?.trim().orEmpty()).apply()
        SmilaBusWidgetProvider.requestUpdate(context)
    }

    fun getWorkStop(): String? = prefs.getString("work_stop", null)?.takeIf { it.isNotBlank() }

    fun setWorkStop(stop: String?) {
        prefs.edit().putString("work_stop", stop?.trim().orEmpty()).apply()
        SmilaBusWidgetProvider.requestUpdate(context)
    }

    // --- Favorite Stops for Departure Board ---
    fun getFavoriteStops(): Set<String> {
        return prefs.getStringSet("favorite_stops", emptySet())?.toSet() ?: emptySet()
    }

    fun toggleFavoriteStop(stopName: String): Boolean {
        val clean = stopName.trim()
        if (clean.isEmpty()) return false
        val current = getFavoriteStops().toMutableSet()
        val added = !current.contains(clean)
        if (added) current.add(clean) else current.remove(clean)
        prefs.edit().putStringSet("favorite_stops", current).apply()
        return added
    }

    // --- Recent Trip Planner History (last 4 unique trips) ---
    fun getRecentTrips(): List<RecentTrip> {
        val raw = prefs.getString("recent_trips", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val f = o.optString("from", "").trim()
                    val t = o.optString("to", "").trim()
                    if (f.isNotEmpty() && t.isNotEmpty()) {
                        add(RecentTrip(f, t))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecentTrip(fromStop: String, toStop: String) {
        val f = fromStop.trim()
        val t = toStop.trim()
        if (f.isEmpty() || t.isEmpty() || f.equals(t, ignoreCase = true)) return
        val updated = buildList {
            add(RecentTrip(f, t))
            getRecentTrips().forEach { existing ->
                if (!(existing.fromStop.equals(f, true) && existing.toStop.equals(t, true))) {
                    add(existing)
                }
            }
        }.take(4)

        val arr = JSONArray()
        updated.forEach { trip ->
            arr.put(JSONObject().apply {
                put("from", trip.fromStop)
                put("to", trip.toStop)
            })
        }
        prefs.edit().putString("recent_trips", arr.toString()).apply()
    }

    fun clearRecentTrips() {
        prefs.edit().remove("recent_trips").apply()
    }

    // --- Time & Schedule Day helpers ---
    fun getCurrentMinutes(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    fun parseTimeStr(timeStr: String?): Int? {
        if (timeStr.isNullOrBlank()) return null
        val clean = timeStr.trim().split(" ")[0]
        val parts = clean.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        return h * 60 + m
    }

    fun extractDayNote(timeStr: String): String? {
        val s = timeStr.trim()
        val openParen = s.indexOf('(')
        val closeParen = s.indexOf(')')
        if (openParen != -1 && closeParen != -1 && closeParen > openParen) {
            return s.substring(openParen + 1, closeParen).trim()
        }
        return null
    }

    fun noteMatchesToday(note: String?): Boolean = noteMatchesDay(note, ScheduleDay.TODAY)

    fun noteMatchesDay(note: String?, day: ScheduleDay): Boolean {
        if (note == null) return true
        val low = note.lowercase()
        val dow = when (day) {
            ScheduleDay.TODAY -> Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
            ScheduleDay.TOMORROW -> Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }.get(Calendar.DAY_OF_WEEK)
            ScheduleDay.WEEKDAYS -> Calendar.TUESDAY
            ScheduleDay.WEEKEND -> Calendar.SATURDAY
        }
        val isWeekend = (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
        val isWeekday = !isWeekend

        return when {
            low.contains("пн-пт") || low.contains("буд") -> isWeekday
            low.contains("сб-нд") || low.contains("вих") -> isWeekend
            low.contains("вт-пт") -> dow in Calendar.TUESDAY..Calendar.FRIDAY
            low.contains("сб") && !low.contains("нд") -> dow == Calendar.SATURDAY
            low.contains("нд") && !low.contains("сб") -> dow == Calendar.SUNDAY
            else -> true
        }
    }

    fun formatDiffMinutes(diff: Int): String {
        return when {
            diff <= 0 -> "зараз"
            diff < 60 -> "через $diff хв"
            else -> {
                val h = diff / 60
                val m = diff % 60
                if (m == 0) "через $h год" else "через $h год $m хв"
            }
        }
    }

    fun formatRide(min: Int): String {
        val h = min / 60
        val m = min % 60
        return when {
            h == 0 -> "$m хв"
            m == 0 -> "$h год"
            else -> "$h год $m хв"
        }
    }

    fun minToHHMM(minutes: Int): String {
        val m = ((minutes % 1440) + 1440) % 1440
        val h = m / 60
        val min = m % 60
        return "%02d:%02d".format(h, min)
    }

    fun findLastDepartureForDay(bus: BusRoute, day: ScheduleDay = ScheduleDay.TODAY): Int? {
        var maxMin: Int? = null
        bus.directionRoutes?.let { dr ->
            listOfNotNull(dr.forward, dr.backward).forEach { dir ->
                dir.departureTimes.forEach { depStr ->
                    val base = parseTimeStr(depStr) ?: return@forEach
                    if (!noteMatchesDay(extractDayNote(depStr), day)) return@forEach
                    if (maxMin == null || base > maxMin!!) maxMin = base
                }
            }
        }
        for (route in bus.routes) {
            for (stop in route.stops) {
                for (timeStr in stop.times) {
                    val t = parseTimeStr(timeStr) ?: continue
                    if (!noteMatchesDay(extractDayNote(timeStr), day)) continue
                    if (maxMin == null || t > maxMin!!) maxMin = t
                }
            }
        }
        return maxMin
    }

    fun findNextDeparture(bus: BusRoute, day: ScheduleDay = ScheduleDay.TODAY): NextDepartureInfo? {
        val cur = if (day == ScheduleDay.TODAY) getCurrentMinutes() else 0
        var bestMinutes: Int? = null
        var bestTimeStr = ""
        var bestStop = ""
        var bestNote: String? = null
        var lastMinutes: Int? = null

        for (route in bus.routes) {
            for (stop in route.stops) {
                for (timeStr in stop.times) {
                    val t = parseTimeStr(timeStr) ?: continue
                    val note = extractDayNote(timeStr)
                    if (!noteMatchesDay(note, day)) continue
                    if (lastMinutes == null || t > lastMinutes) {
                        lastMinutes = t
                    }
                    if (t >= cur && (bestMinutes == null || t < bestMinutes)) {
                        bestMinutes = t
                        bestTimeStr = timeStr.split(" ")[0]
                        bestStop = stop.name
                        bestNote = note
                    }
                }
            }
        }

        // Fallback to directionRoutes if bus.routes was empty
        if (bestMinutes == null) {
            val dr = bus.directionRoutes
            if (dr != null) {
                for (dir in listOfNotNull(dr.forward, dr.backward)) {
                    val firstStopName = dir.stops.firstOrNull()?.name ?: dir.name
                    for (depStr in dir.departureTimes) {
                        val t = parseTimeStr(depStr) ?: continue
                        val note = extractDayNote(depStr)
                        if (!noteMatchesDay(note, day)) continue
                        val curLast = lastMinutes
                        if (curLast == null || t > curLast) {
                            lastMinutes = t
                        }
                        val curBest = bestMinutes
                        if (t >= cur && (curBest == null || t < curBest)) {
                            bestMinutes = t
                            bestTimeStr = minToHHMM(t)
                            bestStop = firstStopName
                            bestNote = note
                        }
                    }
                }
            }
        }

        return bestMinutes?.let { best ->
            val lastMin = lastMinutes
            val isLast = lastMin != null && best >= lastMin
            val untilLast = if (day == ScheduleDay.TODAY && lastMin != null) (lastMin - cur).coerceAtLeast(0) else null
            NextDepartureInfo(
                minutes = best,
                timeFormatted = bestTimeStr,
                stopName = bestStop,
                diffMinutes = if (day == ScheduleDay.TODAY) best - cur else best,
                note = bestNote,
                isLastTrip = isLast,
                lastDepartureFormatted = lastMin?.let { minToHHMM(it) },
                minutesUntilLast = untilLast
            )
        }
    }

    /**
     * Finds the next upcoming bus departures from a specific commuter stop (Home / Work) across all routes.
     */
    fun findUpcomingDeparturesForStop(
        stopName: String,
        day: ScheduleDay = ScheduleDay.TODAY,
        limit: Int = 4
    ): List<StopDepartureItem> {
        val target = normalizeStop(stopName)
        if (target.isEmpty()) return emptyList()

        val now = if (day == ScheduleDay.TODAY) getCurrentMinutes() else 0
        val items = mutableListOf<StopDepartureItem>()
        val seen = mutableSetOf<String>()

        for (bus in getBusRoutes()) {
            // 1. directionRoutes
            var matchedInDir = false
            bus.directionRoutes?.let { dr ->
                listOfNotNull(dr.forward, dr.backward).forEach { dir ->
                    val stop = dir.stops.firstOrNull {
                        val ns = normalizeStop(it.name)
                        ns.contains(target) || target.contains(ns)
                    } ?: return@forEach

                    matchedInDir = true
                    val validTimes = dir.departureTimes.mapNotNull { depStr ->
                        val base = parseTimeStr(depStr) ?: return@mapNotNull null
                        val note = extractDayNote(depStr)
                        if (!noteMatchesDay(note, day)) return@mapNotNull null
                        Pair(base + stop.offsetMin, note)
                    }
                    val lastForDir = validTimes.maxOfOrNull { it.first }
                    val nextForDir = validTimes.filter { it.first >= now }.minByOrNull { it.first }
                    if (nextForDir != null) {
                        val key = "${bus.number}|${nextForDir.first}|${dir.name}"
                        if (seen.add(key)) {
                            items.add(
                                StopDepartureItem(
                                    bus = bus,
                                    directionName = dir.name,
                                    stopName = stop.name,
                                    timeFormatted = minToHHMM(nextForDir.first),
                                    departureMinutes = nextForDir.first,
                                    diffMinutes = nextForDir.first - now,
                                    isLastTrip = lastForDir != null && nextForDir.first >= lastForDir,
                                    note = nextForDir.second
                                )
                            )
                        }
                    }
                }
            }

            // 2. routes fallback
            if (!matchedInDir) {
                for (route in bus.routes) {
                    val stop = route.stops.firstOrNull {
                        val ns = normalizeStop(it.name)
                        ns.contains(target) || target.contains(ns)
                    } ?: continue

                    val validTimes = stop.times.mapNotNull { timeStr ->
                        val m = parseTimeStr(timeStr) ?: return@mapNotNull null
                        val note = extractDayNote(timeStr)
                        if (!noteMatchesDay(note, day)) return@mapNotNull null
                        Pair(m, note)
                    }
                    val lastForDir = validTimes.maxOfOrNull { it.first }
                    val nextForDir = validTimes.filter { it.first >= now }.minByOrNull { it.first }
                    if (nextForDir != null) {
                        val key = "${bus.number}|${nextForDir.first}|${route.direction}"
                        if (seen.add(key)) {
                            items.add(
                                StopDepartureItem(
                                    bus = bus,
                                    directionName = route.direction,
                                    stopName = stop.name,
                                    timeFormatted = minToHHMM(nextForDir.first),
                                    departureMinutes = nextForDir.first,
                                    diffMinutes = nextForDir.first - now,
                                    isLastTrip = lastForDir != null && nextForDir.first >= lastForDir,
                                    note = nextForDir.second
                                )
                            )
                        }
                    }
                }
            }
        }

        return items.sortedBy { it.departureMinutes }.take(limit)
    }

    /**
     * Full electronic departure board for a stop: every bus route & direction passing through it,
     * with its next departure, countdown, next 3 follow-up times, and last-trip indicator.
     */
    fun findBoardEntriesForStop(
        stopName: String,
        day: ScheduleDay = ScheduleDay.TODAY
    ): List<StopBoardEntry> {
        val target = normalizeStop(stopName)
        if (target.isEmpty()) return emptyList()

        val now = if (day == ScheduleDay.TODAY) getCurrentMinutes() else 0
        val entries = mutableListOf<StopBoardEntry>()
        val seen = mutableSetOf<String>()

        for (bus in getBusRoutes()) {
            var matchedInDir = false
            val dr = bus.directionRoutes
            if (dr != null) {
                for (dir in listOfNotNull(dr.forward, dr.backward)) {
                    val stop = dir.stops.firstOrNull {
                        val ns = normalizeStop(it.name)
                        ns.contains(target) || target.contains(ns)
                    } ?: continue

                    matchedInDir = true
                    val validTimes = dir.departureTimes.mapNotNull { depStr ->
                        val base = parseTimeStr(depStr) ?: return@mapNotNull null
                        if (!noteMatchesDay(extractDayNote(depStr), day)) return@mapNotNull null
                        base + stop.offsetMin
                    }.distinct().sorted()

                    if (validTimes.isEmpty()) continue
                    val key = "${bus.number}|${dir.name}"
                    if (!seen.add(key)) continue

                    val upcoming = validTimes.filter { it >= now }
                    val nextMin = upcoming.firstOrNull()
                    val followUps = upcoming.drop(1).take(3).map { minToHHMM(it) }
                    val lastMin = validTimes.last()

                    entries.add(
                        StopBoardEntry(
                            bus = bus,
                            directionName = dir.name,
                            stopName = stop.name,
                            nextTimeFormatted = nextMin?.let { minToHHMM(it) },
                            nextMinutes = nextMin,
                            diffMinutes = nextMin?.let { it - now },
                            followUpTimes = followUps,
                            isLastTrip = nextMin != null && nextMin >= lastMin,
                            totalTripsForDay = validTimes.size
                        )
                    )
                }
            }

            if (!matchedInDir) {
                for (route in bus.routes) {
                    val stop = route.stops.firstOrNull {
                        val ns = normalizeStop(it.name)
                        ns.contains(target) || target.contains(ns)
                    } ?: continue

                    val validTimes = stop.times.mapNotNull { timeStr ->
                        val m = parseTimeStr(timeStr) ?: return@mapNotNull null
                        if (!noteMatchesDay(extractDayNote(timeStr), day)) return@mapNotNull null
                        m
                    }.distinct().sorted()

                    if (validTimes.isEmpty()) continue
                    val key = "${bus.number}|${route.direction}"
                    if (!seen.add(key)) continue

                    val upcoming = validTimes.filter { it >= now }
                    val nextMin = upcoming.firstOrNull()
                    val followUps = upcoming.drop(1).take(3).map { minToHHMM(it) }
                    val lastMin = validTimes.last()

                    entries.add(
                        StopBoardEntry(
                            bus = bus,
                            directionName = route.direction,
                            stopName = stop.name,
                            nextTimeFormatted = nextMin?.let { minToHHMM(it) },
                            nextMinutes = nextMin,
                            diffMinutes = nextMin?.let { it - now },
                            followUpTimes = followUps,
                            isLastTrip = nextMin != null && nextMin >= lastMin,
                            totalTripsForDay = validTimes.size
                        )
                    )
                }
            }
        }

        return entries.sortedWith(
            compareBy<StopBoardEntry> { it.nextMinutes == null }
                .thenBy { it.nextMinutes ?: Int.MAX_VALUE }
                .thenBy { it.bus.number.toIntOrNull() ?: Int.MAX_VALUE }
        )
    }

    fun getAllStopNames(): List<String> {
        val stops = linkedSetOf<String>()
        for (bus in getBusRoutes()) {
            bus.directionRoutes?.forward?.stops?.forEach { stops.add(it.name) }
            bus.directionRoutes?.backward?.stops?.forEach { stops.add(it.name) }
            bus.routes.forEach { r ->
                r.stops.forEach { s -> stops.add(s.name) }
            }
        }
        return stops.sorted()
    }

    fun normalizeStop(name: String): String {
        return name.lowercase()
            .replace("вул.", "")
            .replace("вулиця", "")
            .replace("зуп.", "")
            .replace("зупинка", "")
            .replace("«", "")
            .replace("»", "")
            .replace("\"", "")
            .trim()
    }

    fun planTrip(
        fromName: String,
        toName: String,
        day: ScheduleDay = ScheduleDay.TODAY
    ): List<TripPlanResult> {
        val nf = normalizeStop(fromName)
        val nt = normalizeStop(toName)
        val now = if (day == ScheduleDay.TODAY) getCurrentMinutes() else 0
        val results = mutableListOf<TripPlanResult>()
        val seen = mutableSetOf<String>()

        for (bus in getBusRoutes()) {
            val urban = bus.isUrban
            val rideCap = if (urban) 65 else 180

            // 1. directionRoutes
            bus.directionRoutes?.let { dr ->
                listOfNotNull(dr.forward, dr.backward).forEach { d ->
                    val names = d.stops.map { normalizeStop(it.name) }
                    val fi = names.indexOfFirst { it.contains(nf) || nf.contains(it) }
                    val ti = names.indexOfFirst { it.contains(nt) || nt.contains(it) }
                    if (fi != -1 && ti != -1 && fi < ti) {
                        val fOff = d.stops[fi].offsetMin
                        val tOff = d.stops[ti].offsetMin
                        val ride = tOff - fOff
                        for (depStr in d.departureTimes) {
                            val depMin = parseTimeStr(depStr) ?: continue
                            val note = extractDayNote(depStr)
                            val boardMin = depMin + fOff
                            val arriveMin = depMin + tOff
                            val key = "${bus.number}|$boardMin|$fi|$ti"
                            if (seen.add(key)) {
                                results.add(
                                    TripPlanResult(
                                        busNumber = bus.number,
                                        busTitle = bus.title,
                                        color = bus.color,
                                        dirName = d.name,
                                        urban = urban,
                                        fromName = d.stops[fi].name,
                                        toName = d.stops[ti].name,
                                        boardMin = boardMin,
                                        arriveMin = arriveMin,
                                        rideMin = ride,
                                        note = note,
                                        diff = boardMin - now,
                                        today = noteMatchesDay(note, day),
                                        bus = bus
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 2. routes fallback
            for (route in bus.routes) {
                val names = route.stops.map { normalizeStop(it.name) }
                val fi = names.indexOfFirst { it.contains(nf) || nf.contains(it) }
                val ti = names.indexOfFirst { it.contains(nt) || nt.contains(it) }
                if (fi != -1 && ti != -1 && fi < ti) {
                    val fRaw = route.stops[fi].times
                    val tParsed = route.stops[ti].times.mapNotNull {
                        val m = parseTimeStr(it) ?: return@mapNotNull null
                        Pair(m, extractDayNote(it))
                    }.sortedBy { it.first }

                    val equalLen = fRaw.size == route.stops[ti].times.size
                    fRaw.forEachIndexed { idx, ft ->
                        val bMin = parseTimeStr(ft) ?: return@forEachIndexed
                        val note = extractDayNote(ft)
                        var aMin: Int? = null
                        var ride: Int? = null

                        if (equalLen && idx < route.stops[ti].times.size) {
                            val cand = parseTimeStr(route.stops[ti].times[idx])
                            if (cand != null && cand >= bMin) {
                                aMin = cand
                                ride = cand - bMin
                            }
                        }
                        if (aMin == null) {
                            val cand = tParsed.firstOrNull { it.first >= bMin }
                            if (cand != null && (cand.first - bMin) <= rideCap) {
                                aMin = cand.first
                                ride = cand.first - bMin
                            }
                        }

                        val key = "${bus.number}|$bMin|${route.stops[fi].name}|${route.stops[ti].name}"
                        if (seen.add(key)) {
                            results.add(
                                TripPlanResult(
                                    busNumber = bus.number,
                                    busTitle = bus.title,
                                    color = bus.color,
                                    dirName = route.direction,
                                    urban = urban,
                                    fromName = route.stops[fi].name,
                                    toName = route.stops[ti].name,
                                    boardMin = bMin,
                                    arriveMin = aMin,
                                    rideMin = ride,
                                    note = note,
                                    diff = bMin - now,
                                    today = noteMatchesDay(note, day),
                                    bus = bus
                                )
                            )
                        }
                    }
                }
            }
        }

        // Sort: first upcoming on selected day, then past on selected day, then other days
        results.sortWith { a, b ->
            val aUpcoming = a.today && a.diff >= 0
            val bUpcoming = b.today && b.diff >= 0
            when {
                aUpcoming && !bUpcoming -> -1
                !aUpcoming && bUpcoming -> 1
                aUpcoming && bUpcoming -> a.diff.compareTo(b.diff)
                a.today && !b.today -> -1
                !a.today && b.today -> 1
                else -> a.boardMin.compareTo(b.boardMin)
            }
        }

        return results
    }
}
