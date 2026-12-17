package com.jielu.timetable.data

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable

/** 手机 → 手表：沿用 Wearable Data Layer 的 /jielu/data 通道。 */
object WatchSender {
    fun send(context: Context, json: String, onResult: (String) -> Unit) {
        try {
            Wearable.getNodeClient(context).connectedNodes
                .addOnSuccessListener { nodes ->
                    if (nodes.isNullOrEmpty()) {
                        onResult("no-node")
                        return@addOnSuccessListener
                    }
                    val request = PutDataMapRequest.create("/jielu/data")
                    request.dataMap.putString("json", json)
                    request.dataMap.putLong("sentAt", System.currentTimeMillis())
                    Wearable.getDataClient(context)
                        .putDataItem(request.asPutDataRequest().setUrgent())
                        .addOnCompleteListener { task ->
                            onResult(if (task.isSuccessful) "ok" else "fail")
                        }
                }
                .addOnFailureListener { onResult("no-gms") }
        } catch (error: Throwable) {
            onResult("no-gms")
        }
    }
}
