package com.example.floatai

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

// отдаёт другим приложениям (просмотрщикам) файл, который помощник просит открыть
class FileShareProvider : ContentProvider() {
    companion object {
        const val AUTH = "com.example.floatai.files"
    }

    override fun onCreate(): Boolean = true

    private fun fileOf(uri: Uri): File? {
        val p = uri.path ?: return null
        return try {
            val f = File(p)
            val root = Environment.getExternalStorageDirectory().canonicalPath
            if (f.canonicalPath.startsWith(root) && f.isFile) f else null
        } catch (e: Exception) {
            null
        }
    }

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?,
        selectionArgs: Array<String>?, sortOrder: String?
    ): Cursor? {
        val f = fileOf(uri) ?: return null
        val c = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
        c.addRow(arrayOf<Any>(f.name, f.length()))
        return c
    }

    override fun getType(uri: Uri): String? = fileOf(uri)?.let { Tools.mimeOf(it.name) }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int = 0

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val f = fileOf(uri) ?: throw FileNotFoundException()
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
    }
}
