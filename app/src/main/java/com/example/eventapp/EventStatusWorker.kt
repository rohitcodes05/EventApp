package com.example.eventapp

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.eventapp.data.model.Event
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class EventStatusWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()

        return try {
            val snapshot = FirebaseFirestore.getInstance().collection("events").get().await()
            val events = snapshot.toObjects(Event::class.java)

            val prefs = applicationContext.getSharedPreferences("event_status_prefs", Context.MODE_PRIVATE)

            for (event in events) {
                val status = getNotificationStatus(event) ?: continue
                val key = "status_${event.id}"
                val lastStatus = prefs.getString(key, null)

                if (status != lastStatus) {
                    prefs.edit().putString(key, status).apply()
                    sendNotification(event.id, event.title, status)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.success()
        }
    }

    private fun getNotificationStatus(event: Event): String? {
        val eventDate = event.eventDate ?: return null

        val eventCal = Calendar.getInstance().apply { time = eventDate }
        val todayCal = Calendar.getInstance()
        val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

        val isToday = eventCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                eventCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)
        val isTomorrow = eventCal.get(Calendar.YEAR) == tomorrowCal.get(Calendar.YEAR) &&
                eventCal.get(Calendar.DAY_OF_YEAR) == tomorrowCal.get(Calendar.DAY_OF_YEAR)
        val isYesterday = eventCal.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
                eventCal.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)
        val isLive = isToday && System.currentTimeMillis() >= eventDate.time

        return when {
            isLive -> "Live"
            isToday -> "Today"
            isTomorrow -> "Tomorrow"
            isYesterday -> "Ended"
            else -> null
        }
    }

    private fun sendNotification(eventId: String, title: String, status: String) {
        val message = when (status) {
            "Tomorrow" -> "Kal hai: $title"
            "Today" -> "Aaj hai: $title"
            "Live" -> "Live ho gaya: $title"
            "Ended" -> "Khatam ho gaya: $title"
            else -> return
        }

        val notification = NotificationCompat.Builder(applicationContext, "event_updates")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Event Update")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = applicationContext.getSystemService(NotificationManager::class.java)
        notificationManager.notify((eventId + status).hashCode(), notification)
    }
}