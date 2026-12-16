package com.monsterquest.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.units.Volume
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reads today's step total from Health Connect, Android's shared health store.
 * Samsung Health, Google Fit, Fitbit and others write their steps there.
 */
object HealthSteps {
    const val PROVIDER = "com.google.android.apps.healthdata"
    const val SAMSUNG_HEALTH = "com.sec.android.app.shealth"

    val permissions = setOf(HealthPermission.getReadPermission(StepsRecord::class))

    enum class Status { READY, NEEDS_PERMISSION, NEEDS_INSTALL, UNAVAILABLE }

    private fun sdkStatus(context: Context): Int = HealthConnectClient.getSdkStatus(context, PROVIDER)

    suspend fun status(context: Context): Status = when (sdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> {
            val granted = runCatching {
                HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()
            }.getOrDefault(emptySet())
            if (granted.containsAll(permissions)) Status.READY else Status.NEEDS_PERMISSION
        }
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> Status.NEEDS_INSTALL
        else -> Status.UNAVAILABLE
    }

    /** Opens the Play Store to install or update Health Connect. */
    fun installIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
        setPackage("com.android.vending")
        data = Uri.parse("market://details?id=$PROVIDER&url=healthconnect%3A%2F%2Fonboarding")
        putExtra("overlay", true)
        putExtra("callerId", "com.monsterquest.app")
    }

    /**
     * Steps walked today, or null if Health Connect can't be read.
     * [samsungOnly] counts only steps recorded by Samsung Health.
     */
    suspend fun stepsToday(context: Context, samsungOnly: Boolean): Long? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val client = HealthConnectClient.getOrCreate(context)
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val result = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, Instant.now()),
                dataOriginFilter = if (samsungOnly) setOf(DataOrigin(SAMSUNG_HEALTH)) else emptySet(),
            ),
        )
        result[StepsRecord.COUNT_TOTAL] ?: 0L
    }.getOrNull()

    /**
     * Steps in each hour (0..23) of [day], straight from Health Connect, so
     * the chart also shows hours from before the game was opened. Null if
     * Health Connect can't be read.
     */
    suspend fun stepsByHour(context: Context, day: LocalDate, samsungOnly: Boolean): List<Int>? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val zone = ZoneId.systemDefault()
        val start = day.atStartOfDay(zone).toInstant()
        val end = minOf(day.plusDays(1).atStartOfDay(zone).toInstant(), Instant.now())
        if (!end.isAfter(start)) return List(24) { 0 }
        val client = HealthConnectClient.getOrCreate(context)
        // The raw records, so each one's steps can be spread over the time it covers
        // (some apps write long records that start at midnight).
        val records = mutableListOf<StepsRecord>()
        var page: String? = null
        do {
            val res = client.readRecords(
                ReadRecordsRequest(
                    StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                    dataOriginFilter = if (samsungOnly) setOf(DataOrigin(SAMSUNG_HEALTH)) else emptySet(),
                    pageToken = page,
                ),
            )
            records += res.records
            page = res.pageToken
        } while (page != null && records.size < 5_000)
        // Several apps may record the same walk: use the one with the most steps, then
        // scale it to Health Connect's de-duplicated total for the day.
        val main = records.groupBy { it.metadata.dataOrigin.packageName }.maxByOrNull { (_, rs) -> rs.sumOf { it.count } }?.value.orEmpty()
        val spans = main.map { com.monsterquest.core.Health.StepSpan(it.startTime.toEpochMilli(), it.endTime.toEpochMilli(), it.count) }
        val hours = com.monsterquest.core.Health.spreadByHour(spans, day, zone) ?: return null
        val total = stepsToday(context, samsungOnly) ?: hours.sum().toLong()
        val sum = hours.sum()
        if (sum <= 0 || total <= 0) hours else hours.map { Math.round(it.toDouble() * total / sum).toInt() }
    }.getOrNull()

    // ---- sleep -------------------------------------------------------------------

    /** Asked for separately, so step syncing keeps working whether or not sleep is allowed. */
    val sleepPermissions = setOf(HealthPermission.getReadPermission(SleepSessionRecord::class))

    /** Whether the game may read sleep; null when Health Connect isn't available at all. */
    suspend fun sleepAllowed(context: Context): Boolean? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().containsAll(sleepPermissions)
    }.getOrNull()

    /** Sleep sessions that ended in the last [days] days, with their stages, or null if they can't be read. */
    suspend fun recentSleep(context: Context, days: Long = 7): List<com.monsterquest.core.SleepNight>? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val end = Instant.now()
        val records = HealthConnectClient.getOrCreate(context).readRecords(
            ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(end.minus(Duration.ofDays(days)), end)),
        ).records
        records.map { r ->
            fun mins(vararg types: Int) = r.stages.filter { it.stage in types }
                .sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }.toInt()
            com.monsterquest.core.SleepNight(
                startMs = r.startTime.toEpochMilli(),
                endMs = r.endTime.toEpochMilli(),
                deepMin = mins(SleepSessionRecord.STAGE_TYPE_DEEP),
                lightMin = mins(SleepSessionRecord.STAGE_TYPE_LIGHT, SleepSessionRecord.STAGE_TYPE_SLEEPING),
                remMin = mins(SleepSessionRecord.STAGE_TYPE_REM),
                awakeMin = mins(SleepSessionRecord.STAGE_TYPE_AWAKE, SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED, SleepSessionRecord.STAGE_TYPE_OUT_OF_BED),
            )
        }
    }.getOrNull()

    // ---- workouts ----------------------------------------------------------------

    /** Asked for separately: workouts, the heart rate during them, and resting heart rate for the zones. */
    val workoutPermissions = setOf(
        HealthPermission.getReadPermission(androidx.health.connect.client.records.ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(androidx.health.connect.client.records.HeartRateRecord::class),
        HealthPermission.getReadPermission(androidx.health.connect.client.records.RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(androidx.health.connect.client.records.TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(androidx.health.connect.client.records.ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(androidx.health.connect.client.records.DistanceRecord::class),
    )

    /** Whether every workout permission is granted (older grants lack calories and distance). */
    suspend fun workoutExtrasAllowed(context: Context): Boolean = runCatching {
        HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().containsAll(workoutPermissions)
    }.getOrDefault(false)

    /** Workout apps the game can see (listed in the manifest's queries) and open from a workout. */
    val KNOWN_WORKOUT_APPS = listOf(
        "com.whoop.android", "com.google.android.apps.fitness", "com.sec.android.app.shealth", "com.fitbit.FitbitMobile",
        "com.garmin.android.apps.connectmobile", "com.strava", "com.ouraring.oura", "fi.polar.polarflow",
        "com.huawei.health", "com.mi.health", "com.xiaomi.wearable", "com.onepeloton.callisto",
    )

    /** An installed app's name, or null when it isn't installed (or can't be seen). */
    fun appLabel(context: Context, pkg: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrNull() ?: appName(pkg)?.takeIf { context.packageManager.getLaunchIntentForPackage(pkg) != null }

    /** Every app you can open from the home screen (except this one), as package to name, by name. */
    fun launchableApps(context: Context): List<Pair<String, String>> = runCatching {
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(main, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != context.packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }.getOrDefault(emptyList())

    /** The workout apps installed here that can be opened, as package to name, for the Settings choice. */
    fun installedWorkoutApps(context: Context, seen: Collection<String> = emptyList()): List<Pair<String, String>> {
        val pm = context.packageManager
        return (seen + KNOWN_WORKOUT_APPS).distinct().mapNotNull { pkg ->
            if (pm.getLaunchIntentForPackage(pkg) == null) null else pkg to (appLabel(context, pkg) ?: pkg)
        }.distinctBy { it.second }
    }

    /**
     * Opens the first of [packages] that's installed: the workout app chosen in
     * Settings, then the app that recorded the workout. Never Health Connect,
     * which only passes data between apps. False when none could be opened.
     */
    fun openWorkoutApp(context: Context, packages: List<String?>): Boolean {
        for (pkg in packages.filterNotNull().distinct()) {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg) ?: continue
            if (runCatching { context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return true
        }
        return false
    }

    /** Sums a record type over [a, b] from one app only, counting the part of each record that falls inside. */
    private suspend fun <T : androidx.health.connect.client.records.Record> sumFrom(
        client: HealthConnectClient, type: kotlin.reflect.KClass<T>, a: Instant, b: Instant, pkg: String,
        times: (T) -> Pair<Instant, Instant>, value: (T) -> Double,
    ): Double? = runCatching {
        val recs = client.readRecords(ReadRecordsRequest(type, TimeRangeFilter.between(a, b), dataOriginFilter = setOf(DataOrigin(pkg)))).records
        if (recs.isEmpty()) return@runCatching null
        recs.sumOf { r ->
            val (rs, re) = times(r)
            val span = (re.toEpochMilli() - rs.toEpochMilli()).coerceAtLeast(1)
            val inside = (minOf(b.toEpochMilli(), re.toEpochMilli()) - maxOf(a.toEpochMilli(), rs.toEpochMilli())).coerceAtLeast(0)
            value(r) * inside / span
        }
    }.getOrNull()

    /** Whether the game may read workouts; null when Health Connect isn't available at all. */
    suspend fun workoutsAllowed(context: Context): Boolean? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val granted = HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions()
        granted.contains(HealthPermission.getReadPermission(androidx.health.connect.client.records.ExerciseSessionRecord::class))
    }.getOrNull()

    private fun kindOf(type: Int): com.monsterquest.core.WorkoutKind {
        val E = androidx.health.connect.client.records.ExerciseSessionRecord
        return when (type) {
            E.EXERCISE_TYPE_WALKING, E.EXERCISE_TYPE_HIKING -> com.monsterquest.core.WorkoutKind.WALK
            E.EXERCISE_TYPE_RUNNING, E.EXERCISE_TYPE_RUNNING_TREADMILL -> com.monsterquest.core.WorkoutKind.RUN
            E.EXERCISE_TYPE_BIKING, E.EXERCISE_TYPE_BIKING_STATIONARY -> com.monsterquest.core.WorkoutKind.CYCLE
            E.EXERCISE_TYPE_SWIMMING_POOL, E.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> com.monsterquest.core.WorkoutKind.SWIM
            E.EXERCISE_TYPE_STRENGTH_TRAINING, E.EXERCISE_TYPE_WEIGHTLIFTING, E.EXERCISE_TYPE_CALISTHENICS -> com.monsterquest.core.WorkoutKind.STRENGTH
            E.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING, E.EXERCISE_TYPE_BOOT_CAMP -> com.monsterquest.core.WorkoutKind.HIIT
            E.EXERCISE_TYPE_YOGA, E.EXERCISE_TYPE_PILATES, E.EXERCISE_TYPE_STRETCHING -> com.monsterquest.core.WorkoutKind.YOGA
            E.EXERCISE_TYPE_ROWING, E.EXERCISE_TYPE_ROWING_MACHINE -> com.monsterquest.core.WorkoutKind.ROWING
            E.EXERCISE_TYPE_SOCCER, E.EXERCISE_TYPE_BASKETBALL, E.EXERCISE_TYPE_TENNIS, E.EXERCISE_TYPE_BADMINTON,
            E.EXERCISE_TYPE_VOLLEYBALL, E.EXERCISE_TYPE_MARTIAL_ARTS, E.EXERCISE_TYPE_BOXING -> com.monsterquest.core.WorkoutKind.SPORTS
            else -> com.monsterquest.core.WorkoutKind.OTHER
        }
    }

    /**
     * Workouts that ended in the last week, minute by minute: the average heart
     * rate (when a watch recorded one) and the steps taken in each minute.
     */
    suspend fun recentWorkouts(context: Context, days: Long = 7): List<com.monsterquest.core.WorkoutSession>? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val client = HealthConnectClient.getOrCreate(context)
        val end = Instant.now()
        val sessions = client.readRecords(
            ReadRecordsRequest(androidx.health.connect.client.records.ExerciseSessionRecord::class, TimeRangeFilter.between(end.minus(Duration.ofDays(days)), end)),
        ).records
        sessions.map { w ->
            val range = TimeRangeFilter.between(w.startTime, w.endTime)
            val start = w.startTime.toEpochMilli()
            val mins = ((w.endTime.toEpochMilli() - start) / 60_000L).toInt().coerceIn(1, 24 * 60)
            val beats = Array(mins) { mutableListOf<Long>() }
            runCatching {
                client.readRecords(ReadRecordsRequest(androidx.health.connect.client.records.HeartRateRecord::class, range)).records
                    .flatMap { it.samples }
                    .forEach { smp -> ((smp.time.toEpochMilli() - start) / 60_000L).toInt().takeIf { it in 0 until mins }?.let { beats[it] += smp.beatsPerMinute } }
            }
            // Steps spread evenly over the time each record covers.
            val steps = DoubleArray(mins)
            runCatching {
                client.readRecords(ReadRecordsRequest(StepsRecord::class, range)).records.forEach { r ->
                    val a = ((r.startTime.toEpochMilli() - start) / 60_000.0).coerceIn(0.0, mins.toDouble())
                    val b = ((r.endTime.toEpochMilli() - start) / 60_000.0).coerceIn(0.0, mins.toDouble())
                    val span = (b - a).coerceAtLeast(1.0 / 60)
                    var m = a.toInt()
                    while (m < mins && m < b) {
                        val overlap = minOf(b, m + 1.0) - maxOf(a, m.toDouble())
                        if (overlap > 0) steps[m] += r.count * overlap / span
                        m++
                    }
                }
            }
            val pkg = w.metadata.dataOrigin.packageName
            val kcal = sumFrom(client, androidx.health.connect.client.records.TotalCaloriesBurnedRecord::class, w.startTime, w.endTime, pkg, { it.startTime to it.endTime }) { it.energy.inKilocalories }
                ?: sumFrom(client, androidx.health.connect.client.records.ActiveCaloriesBurnedRecord::class, w.startTime, w.endTime, pkg, { it.startTime to it.endTime }) { it.energy.inKilocalories }
            val meters = sumFrom(client, androidx.health.connect.client.records.DistanceRecord::class, w.startTime, w.endTime, pkg, { it.startTime to it.endTime }) { it.distance.inMeters }
            com.monsterquest.core.WorkoutSession(
                id = w.metadata.id,
                startMs = start,
                endMs = w.endTime.toEpochMilli(),
                kind = kindOf(w.exerciseType),
                minutes = List(mins) { i -> com.monsterquest.core.WorkoutMinute(beats[i].takeIf { it.isNotEmpty() }?.average()?.toInt(), steps[i].toInt()) },
                source = appName(pkg) ?: appLabel(context, pkg),
                title = w.title?.takeIf { it.isNotBlank() },
                sourcePackage = pkg,
                calories = kcal?.takeIf { it >= 1 }?.toInt(),
                distanceMeters = meters?.takeIf { it >= 10 },
            )
        }
    }.getOrNull()

    /** A friendly name for the app that recorded a workout; null for ones we don't know. */
    fun appName(pkg: String): String? = when {
        pkg.startsWith("com.whoop") -> "WHOOP"
        pkg == "com.google.android.apps.fitness" -> "Google Fit"
        pkg.contains("shealth") || pkg.startsWith("com.samsung.android.health") -> "Samsung Health"
        pkg.startsWith("com.fitbit") -> "Fitbit"
        pkg.startsWith("com.garmin") -> "Garmin Connect"
        pkg.startsWith("com.strava") -> "Strava"
        pkg.startsWith("com.ouraring") -> "Oura"
        pkg.startsWith("fi.polar") -> "Polar Flow"
        pkg.startsWith("com.huawei.health") -> "Huawei Health"
        pkg.startsWith("com.xiaomi") || pkg.startsWith("com.mc.miband") -> "Mi Fitness"
        pkg.startsWith("com.peloton") -> "Peloton"
        else -> null
    }

    /** The latest resting heart rate in the last month, if any. */
    suspend fun restingHeartRate(context: Context): Int? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val end = Instant.now()
        HealthConnectClient.getOrCreate(context).readRecords(
            ReadRecordsRequest(androidx.health.connect.client.records.RestingHeartRateRecord::class, TimeRangeFilter.between(end.minus(Duration.ofDays(30)), end)),
        ).records.maxByOrNull { it.time }?.beatsPerMinute?.toInt()
    }.getOrNull()

    // ---- water -------------------------------------------------------------------

    /** Read and write: water logged elsewhere shows in the game, and glasses added in the game reach Health Connect. */
    val waterPermissions = setOf(
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getWritePermission(HydrationRecord::class),
    )

    /** Whether the game may sync water; null when Health Connect isn't available at all. */
    suspend fun waterAllowed(context: Context): Boolean? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().containsAll(waterPermissions)
    }.getOrNull()

    /** Milliliters of water logged on each of the last [days] days (epoch day -> ml), from every app; null if unreadable. */
    suspend fun waterByDay(context: Context, days: Long, zone: ZoneId = ZoneId.systemDefault()): Map<Long, Double>? = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return null
        val today = LocalDate.now(zone)
        val start = today.minusDays(days - 1).atStartOfDay(zone).toInstant()
        val records = HealthConnectClient.getOrCreate(context).readRecords(
            ReadRecordsRequest(HydrationRecord::class, TimeRangeFilter.between(start, Instant.now())),
        ).records
        records.groupBy { it.startTime.atZone(zone).toLocalDate().toEpochDay() }
            .mapValues { (_, rs) -> rs.sumOf { it.volume.inMilliliters } }
    }.getOrNull()

    /** Logs [ml] of water just now. Returns whether it was saved. */
    suspend fun addWater(context: Context, ml: Double): Boolean = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return false
        val end = Instant.now()
        val start = end.minusSeconds(60)
        val offset = ZoneId.systemDefault().rules.getOffset(end)
        HealthConnectClient.getOrCreate(context).insertRecords(
            listOf(HydrationRecord(startTime = start, startZoneOffset = offset, endTime = end, endZoneOffset = offset, volume = Volume.milliliters(ml))),
        )
        true
    }.getOrDefault(false)

    /**
     * Takes back the latest water the game logged today (other apps' entries
     * can only be changed in those apps). Returns whether one was removed.
     */
    suspend fun removeLastWater(context: Context, zone: ZoneId = ZoneId.systemDefault()): Boolean = runCatching {
        if (sdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return false
        val client = HealthConnectClient.getOrCreate(context)
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val ours = client.readRecords(
            ReadRecordsRequest(
                HydrationRecord::class,
                TimeRangeFilter.between(start, Instant.now()),
                dataOriginFilter = setOf(DataOrigin(context.packageName)),
            ),
        ).records
        val last = ours.maxByOrNull { it.endTime } ?: return false
        client.deleteRecords(HydrationRecord::class, listOf(last.metadata.id), emptyList())
        true
    }.getOrDefault(false)
}
