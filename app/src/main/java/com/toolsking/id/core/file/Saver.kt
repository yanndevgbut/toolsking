package com.toolsking.id.core.file

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

object Saver {

    /**
     * Creates a file inside a SAF tree the user granted. Returns the new document URI,
     * or null when the tree no longer exists (user deleted it, permission revoked).
     */
    fun createFile(
        context: Context,
        treeUri: Uri,
        mime: String,
        displayName: String
    ): Uri? {
        val resolver = context.contentResolver
        val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (treeDocId != null) {
            val dirUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val created = runCatching {
                DocumentsContract.createDocument(resolver, dirUri, mime, displayName)
            }.getOrNull()
            if (created != null) return created
        }
        val dir = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        val file = runCatching { dir.createFile(mime, displayName) }.getOrNull() ?: return null
        return file.uri
    }

    fun write(
        context: Context,
        treeUri: Uri,
        mime: String,
        displayName: String,
        bytes: ByteArray
    ): Uri? {
        val target = createFile(context, treeUri, mime, displayName) ?: return null
        context.contentResolver.openOutputStream(target)?.use { it.write(bytes) }
            ?: return null
        return target
    }
}
