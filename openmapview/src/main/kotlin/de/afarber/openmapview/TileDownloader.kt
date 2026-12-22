/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.readRawBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException

internal class TileDownloader {
    companion object {
        private val TAG = TileDownloader::class.java.simpleName

        internal const val SLF4J_VERBOSITY = "slf4j.internal.verbosity"

        /**
         * Ktor logs through SLF4J, which prints a warning to System.err when the app has
         * no SLF4J provider. Keeps SLF4J quiet about itself, unless the app has decided on it.
         * SLF4J reads the property once, when its first logger is created.
         */
        internal fun silenceSlf4j() {
            if (System.getProperty(SLF4J_VERBOSITY) == null) {
                System.setProperty(SLF4J_VERBOSITY, "ERROR")
            }
        }
    }

    init {
        // Before the client below creates the first logger
        silenceSlf4j()
    }

    private val client =
        HttpClient(Android) {
            engine {
                connectTimeout = 10_000
                socketTimeout = 10_000
            }
        }

    suspend fun downloadTile(url: String): Bitmap? = downloadTileBytes(url)?.let { decodeTile(it) }

    /**
     * Downloads a tile and returns its bytes as sent by the server, or null on failure.
     * Used to store tiles on disk without decoding and re-encoding them.
     */
    suspend fun downloadTileBytes(url: String): ByteArray? =
        try {
            val response =
                client.get(url) {
                    header("User-Agent", UserAgent.value)
                }
            if (!response.status.isSuccess()) {
                Log.w(TAG, "Failed to download tile from ${url.withoutQuery()}: HTTP ${response.status.value}")
                null
            } else {
                response.readRawBytes()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Without the stack trace, which repeats the message with the whole URL
            Log.e(TAG, "Failed to download tile from ${url.withoutQuery()}: ${e.javaClass.simpleName}: ${e.message.withoutQueryOf(url)}")
            null
        }

    fun close() {
        client.close()
    }
}

/**
 * The URL without its query, for log messages: the query of a tile URL holds the API key.
 */
internal fun String.withoutQuery(): String = substringBefore('?')

/**
 * An error message for the log, with [url] replaced by [withoutQuery]: e.g. timeouts name
 * the URL of the request.
 */
internal fun String?.withoutQueryOf(url: String): String? = this?.replace(url, url.withoutQuery())

/**
 * Decodes tile image bytes with RGB_565 to reduce memory usage
 * (2 bytes per pixel vs 4 bytes for ARGB_8888).
 */
internal fun decodeTile(
    bytes: ByteArray,
    offset: Int = 0,
    length: Int = bytes.size - offset,
): Bitmap? {
    val options =
        BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
            inScaled = false
        }
    return BitmapFactory.decodeByteArray(bytes, offset, length, options)
}
